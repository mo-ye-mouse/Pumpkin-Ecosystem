/**
 * 课表爬取脚本 - 使用 Playwright
 * 用法: node scripts/scheduleScraper.mjs <username> <password>
 *
 * 输出: 登录页面的 HTML 内容和课表信息
 */

import { chromium } from 'playwright';

const username = process.argv[2];
const password = process.argv[3];

if (!username || !password) {
  console.error('用法: node scripts/scheduleScraper.mjs <学号> <密码>');
  process.exit(1);
}

let browser;
try {
  browser = await chromium.launch({
    channel: 'chrome',    // 复用系统已安装的 Chrome
    headless: true,
    args: ['--no-sandbox'],
  });
  const page = await browser.newPage({ viewport: { width: 1280, height: 800 } });

  console.log('[Scraper] 打开 CAS 登录页...');
  await page.goto('https://cas.usc.edu.cn/lyuapServer/login', {
    waitUntil: 'networkidle',
    timeout: 60000,
  });

  console.log('[Scraper] 填写账号...');
  await page.waitForSelector('#userName', { timeout: 10000 });
  await page.fill('#userName', username);

  console.log('[Scraper] 填写密码...');
  await page.waitForSelector('#password', { timeout: 10000 });
  await page.fill('#password', password);

  console.log('[Scraper] 点击登录...');
  await page.click('button:has-text("登 录")', { timeout: 10000 });

  // 等待跳转（最多 60 秒）
  console.log('[Scraper] 等待登录跳转...');
  let loggedIn = false;
  for (let i = 0; i < 24; i++) {
    await page.waitForTimeout(2500);
    const url = page.url();
    if (url.includes('jsxsd') || url.includes('xsMain') || url.includes('jwzx.usc')) {
      console.log(`[Scraper] 登录成功（第 ${i + 1} 次轮询）`);
      loggedIn = true;
      break;
    }
    const bodyText = await page.locator('body').innerText().catch(() => '');
    if (/密码错误|PASSERROR|登录失败|用户名密码/.test(bodyText)) {
      console.log(JSON.stringify({ success: false, error: 'CAS 登录失败，请检查账号密码' }));
      await browser.close();
      browser = null;
      process.exit(1);
    }
  }

  // 等待页面导航稳定
  await page.waitForLoadState('domcontentloaded').catch(() => {});
  await page.waitForTimeout(1000);

  if (loggedIn) {
    console.log('[Scraper] 访问课表页面...');
    await page.goto('http://jwzx.usc.edu.cn:8924/jsxsd/framework/xsMain.jsp', {
      waitUntil: 'domcontentloaded',
      timeout: 30000,
    }).catch(() => {});
  }

  // 获取页面 HTML（有重试，应对页面仍在导航的情况）
  let content = '';
  for (let attempt = 0; attempt < 5; attempt++) {
    try {
      await page.waitForLoadState('domcontentloaded', { timeout: 5000 }).catch(() => {});
      await page.waitForTimeout(500);
      content = await page.content();
      break;
    } catch (e) {
      if (attempt < 4) {
        console.warn(`[Scraper] 获取内容重试 ${attempt + 1}/5: ${e.message}`);
        await page.waitForTimeout(2000);
      } else {
        content = await page.evaluate(() => document.documentElement.outerHTML);
      }
    }
  }

  console.log(JSON.stringify({ success: true, username, contentLength: content.length }));

} catch (e) {
  console.log(JSON.stringify({ success: false, error: e.message }));
} finally {
  if (browser) await browser.close().catch(() => {});
}
