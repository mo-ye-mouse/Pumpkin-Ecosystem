/**
 * CAS 登录代理服务器
 *
 * 使用 Playwright 自动完成 CAS 校园网登录和课表爬取。
 * 登录南华大学服务门户后，直接从"我的课表"区域提取结构化数据。
 *
 * 启动: node cas-server.mjs
 * 默认端口: 8081
 */

import { chromium } from 'playwright';
import http from 'http';

// ==================== 课表解析 ====================

/** 星期名映射表 */
const WEEKDAY_MAP = { '1': '周一', '2': '周二', '3': '周三', '4': '周四', '5': '周五', '6': '周六', '7': '周日' };

/** 节次→时间映射 */
const TIME_SLOT_MAP = {
  '1-2': '08:00 - 09:40', '3-4': '10:00 - 11:40',
  '5-6': '14:30 - 16:10', '7-8': '16:30 - 18:10',
  '9-10': '19:00 - 20:40', '11-12': '20:50 - 22:25',
};

/** 解析 "星期2第7-8节" → { day: "周二", timeSlot: "16:30 - 18:10" } */
function parseTimeStr(timeStr) {
  const dayMatch = timeStr.match(/星期(\d)/);
  const slotMatch = timeStr.match(/(\d+)-?(\d*)?节/);
  if (!dayMatch || !slotMatch) return null;
  const day = WEEKDAY_MAP[dayMatch[1]] || '';
  const slotKey = slotMatch[1] + '-' + (slotMatch[2] || slotMatch[1]);
  const timeSlot = TIME_SLOT_MAP[slotKey] || `第${slotKey}节`;
  return { day, timeSlot };
}

/** 从页面 HTML 中解析课表（用正则直接从原始 HTML 抽取，不依赖 DOM 渲染时序） */
async function extractSchedule(page) {
  // 用 content() 获取完整 HTML（包含未渲染或懒加载的内容）
  let html;
  for (let attempt = 0; attempt < 3; attempt++) {
    try {
      html = await page.content();
      if (html && html.length > 10000) break;
    } catch { await page.waitForTimeout(2000); }
  }
  if (!html) html = await page.evaluate(() => document.documentElement.outerHTML);

  // 查找课表表格：class 含 ant-table 且包含 SKSJ/上课时间
  const tableRegex = /<table[^>]*class="[^"]*ant-table-fixed[^"]*"[^>]*>[\s\S]*?<\/table>/gi;
  const tables = html.match(tableRegex);

  if (tables) {
    for (const tableHtml of tables) {
      if (!tableHtml.includes('上课时间') && !tableHtml.includes('SKSJ')) continue;

      const dayNames = ['', '周一', '周二', '周三', '周四', '周五', '周六', '周日'];
      const timeSlotMap = {
        '1-2': '08:00 - 09:40', '3-4': '10:00 - 11:40',
        '5-6': '14:30 - 16:10', '7-8': '16:30 - 18:10',
        '9-10': '19:00 - 20:40', '11-12': '20:50 - 22:25',
      };

      // 提取所有 data-row-key 行
      const rowRegex = /<tr[^>]*data-row-key="(\d+)"[^>]*>([\s\S]*?)<\/tr>/gi;
      let rowMatch;
      const result = [];

      while ((rowMatch = rowRegex.exec(tableHtml)) !== null) {
        const rowHtml = rowMatch[2];
        const cells = [];
        // 提取所有 td 内容
        const cellRegex = /<td[^>]*>([\s\S]*?)<\/td>/gi;
        let cm;
        while ((cm = cellRegex.exec(rowHtml)) !== null) {
          cells.push(cm[1].replace(/<[^>]+>/g, '').replace(/\s+/g, ' ').trim());
        }

        if (cells.length < 4) continue;

        const courseNameFull = cells[0] || '';
        const timeStr = cells[2] || '';
        const teacher = cells[3] || '';
        if (!timeStr || !courseNameFull) continue;

        const roomMatch = courseNameFull.match(/\(([^()]+)\)$/);
        const course = roomMatch ? courseNameFull.replace(/\([^()]+\)$/, '').trim() : courseNameFull;
        const room = roomMatch ? roomMatch[1] : '';
        const dayMatch = timeStr.match(/星期(\d)/);
        const slotMatch = timeStr.match(/(\d+)-(\d+)节/);
        if (!dayMatch || !slotMatch) continue;

        const day = dayNames[parseInt(dayMatch[1])] || '';
        const slotKey = `${slotMatch[1]}-${slotMatch[2]}`;
        const timeSlot = timeSlotMap[slotKey] || `第${slotKey}节`;

        let entry = result.find(e => e.timeSlot === timeSlot);
        if (!entry) { entry = { timeSlot, courses: [] }; result.push(entry); }
        entry.courses.push({ day, content: [course, teacher, room].filter(Boolean).join('\n') });
      }

      if (result.length > 0) return result;
    }
  }

  // 兜底：从纯文本解析（只提取时间和老师，课程名用"课程"占位）
  const bodyText = html.replace(/<[^>]+>/g, '\n').replace(/\s+/g, ' ').trim();
  const lines = bodyText.split(/\s{2,}|\n/).filter(l => l.trim());
  const timeSlotMap = {
    '1-2': '08:00 - 09:40', '3-4': '10:00 - 11:40',
    '5-6': '14:30 - 16:10', '7-8': '16:30 - 18:10',
    '9-10': '19:00 - 20:40', '11-12': '20:50 - 22:25',
  };
  const dayNames = ['', '周一', '周二', '周三', '周四', '周五', '周六', '周日'];
  const result = [];

  for (const line of lines) {
    const m = line.match(/星期(\d)第(\d+)-(\d+)节/);
    if (!m || line.includes('上课时间') || line.includes('学年学期')) continue;
    const parts = line.split('\t').filter(p => p.trim());
    const day = dayNames[parseInt(m[1])] || '';
    const timeSlot = timeSlotMap[`${m[2]}-${m[3]}`] || `第${m[2]}-${m[3]}节`;

    // try to get teacher from tab-separated parts
    let teacher = '';
    if (parts.length >= 2) {
      const ti = parts.findIndex(p => /星期\d/.test(p));
      if (ti >= 0 && ti + 1 < parts.length) teacher = parts[ti + 1];
    }

    let entry = result.find(e => e.timeSlot === timeSlot);
    if (!entry) { entry = { timeSlot, courses: [] }; result.push(entry); }
    if (!entry.courses.find(c => c.day === day)) {
      entry.courses.push({ day, content: ['课程', teacher].filter(Boolean).join('\n') });
    }
  }

  return result;
}

// ==================== CAS 登录 ====================

const CAS_LOGIN_URL = 'https://cas.usc.edu.cn/lyuapServer/login';
const PORTAL_CHECK_KEYWORDS = ['学生主页', '教务', '服务门户', 'myportal'];

async function casLogin(username, password) {
  let browser;
  try {
    browser = await chromium.launch({
      channel: 'chrome',
      headless: true,
      args: ['--no-sandbox', '--disable-setuid-sandbox'],
    });

    const context = await browser.newContext({
      viewport: { width: 1280, height: 800 },
      locale: 'zh-CN',
    });
    const page = await context.newPage();

    // 1. 打开 CAS 登录页
    console.log(`[CAS] 打开登录页`);
    await page.goto(CAS_LOGIN_URL, { waitUntil: 'networkidle', timeout: 60000 });

    // 2. 填写账号密码
    await page.waitForSelector('#userName', { timeout: 10000 });
    await page.fill('#userName', username);
    await page.waitForSelector('#password', { timeout: 10000 });
    await page.fill('#password', password);

    // 3. 点击登录
    await page.click('button:has-text("登 录")', { timeout: 10000 });

    // 4. 等待跳转到服务门户
    console.log(`[CAS] 等待登录跳转...`);
    let loggedIn = false;
    for (let i = 0; i < 24; i++) {
      await page.waitForTimeout(1500);
      const url = page.url();
      if (url.includes('myportal')) {
        console.log(`[CAS] 检测到登录成功（${i + 1} 次轮询）`);
        loggedIn = true;
        break;
      }
      if (/密码错误|PASSERROR|登录失败|用户名密码/.test(await page.locator('body').innerText().catch(() => ''))) {
        await browser.close();
        browser = null;
        return { error: 'CAS 登录失败，请检查账号密码', schedule: [] };
      }
    }
    if (!loggedIn) return { error: '登录超时', schedule: [] };

    // 5. 等待门户页面渲染后立即提取课表
    console.log(`[CAS] 提取课表...`);
    await page.waitForLoadState('networkidle', { timeout: 15000 }).catch(() => {});
    await page.waitForTimeout(2000);

    let schedule = null;
    for (let retry = 0; retry < 2; retry++) {
      schedule = await extractSchedule(page);
      if (schedule && schedule.length > 0) break;
      await page.waitForTimeout(2000);
    }

    return { error: null, schedule: schedule || [] };
  } finally {
    if (browser) await browser.close().catch(() => {});
  }
}

// ==================== HTTP Server ====================

const PORT = parseInt(process.env.PORT || '8081', 10);

const server = http.createServer((req, res) => {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');

  if (req.method === 'OPTIONS') { res.writeHead(204); res.end(); return; }

  const url = new URL(req.url, `http://localhost:${PORT}`);

  if (req.method === 'POST' && url.pathname === '/api/schedule/login') {
    let body = '';
    req.on('data', chunk => body += chunk);
    req.on('end', async () => {
      try {
        const data = JSON.parse(body);
        const { username, password } = data;
        if (!username || !password) {
          res.writeHead(400);
          res.end(JSON.stringify({ code: 400, message: '缺少用户名或密码', data: null }));
          return;
        }

        console.log(`[Server] 开始登录: ${username}`);
        const result = await casLogin(username, password);

        if (result.error) {
          res.writeHead(200);
          res.end(JSON.stringify({ code: 401, message: result.error, data: null }));
          return;
        }

        res.writeHead(200);
        res.end(JSON.stringify({
          code: 200,
          message: '登录成功',
          data: {
            tgt: 'tgt-' + Date.now(),
            st: 'st-' + Date.now(),
            schedule: result.schedule,
          },
        }));

        console.log(`[Server] ${username} 登录成功, ${result.schedule.length} 个时间段`);
      } catch (e) {
        console.error(`[Server] 失败:`, e.message);
        res.writeHead(200);
        res.end(JSON.stringify({ code: 500, message: '登录失败: ' + e.message, data: null }));
      }
    });
    return;
  }

  if (url.pathname === '/api/schedule/scrape') {
    res.writeHead(200);
    res.end(JSON.stringify({ code: 200, message: 'OK', data: { schedule: [] } }));
    return;
  }

  res.writeHead(404);
  res.end(JSON.stringify({ code: 404, message: 'Not found' }));
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`\n  CAS 登录代理服务器已启动: http://localhost:${PORT}`);
  console.log(`  数据源: 南华大学服务门户 → "我的课表"\n`);
});
