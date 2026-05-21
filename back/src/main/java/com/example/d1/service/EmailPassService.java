package com.example.d1.service;

import com.example.d1.entity.SysConfig;
import com.example.d1.entity.Users;
import com.example.d1.repository.SysConfigRepository;
import com.example.d1.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.TimeUnit;

@Service
public class EmailPassService {
    private static final String USER_TOTAL_SPACE_KEY = "user.init.space";
    // 默认空间大小：1GB (1024 * 1024 * 1024字节)
    private static final long DEFAULT_TOTAL_SPACE = 1073741824L;
    // 验证码有效期统一为5分钟
    private static final int CODE_EXPIRATION_MINUTES = 5;
    private static final Logger log = LoggerFactory.getLogger(EmailPassService.class);

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private SysConfigRepository sysConfigRepository;  // 注入的仓库实例

    @Autowired
    private UserRepository userRepository;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public void sendVerificationCode(String targetEmail) throws Exception {
        // 1. 生成6位随机验证码
        String code = generate6DigitCode();

        // 2. 存储验证码到Redis，设置5分钟过期（与邮件内容保持一致）
        String redisKey = "email:code:" + targetEmail;
        redisTemplate.opsForValue().set(redisKey, code, CODE_EXPIRATION_MINUTES, TimeUnit.MINUTES);

        // 3. 发送邮件
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(targetEmail);
        message.setSubject("【验证码】您的邮箱验证");
        message.setText("您的验证码是：" + code + "，有效期" + CODE_EXPIRATION_MINUTES + "分钟，请不要泄露给他人。");

        mailSender.send(message);
    }

    private String generate6DigitCode() {
        // 生成100000-999999之间的随机数
        int code = new Random().nextInt(900000) + 100000;
        return String.valueOf(code);
    }

    @Transactional(rollbackFor = Exception.class)
    public void registerUser(Map<String, String> request) throws Exception {
        log.info("开始执行用户注册，参数：{}", request);
        // 校验空值
        String email = request.get("email");
        String password = request.get("password");
        String name = request.get("name");

        // 更严格的参数校验
        if (email == null || email.trim().isEmpty() || !email.contains("@")) {
            log.error("注册失败：邮箱为空或格式不正确");
            throw new Exception("邮箱不能为空且格式必须正确");
        }
        if (password == null || password.trim().isEmpty()) {
            log.error("注册失败：密码为空");
            throw new Exception("密码不能为空");
        }
        if (name == null || name.trim().isEmpty()) {
            log.error("注册失败：用户名为空");
            throw new Exception("用户名不能为空");
        }

        if (password.length() < 8 || password.length() > 16) {
            log.error("注册失败：密码长度不符合要求（当前{}位，需8-16位）", password.length());
            throw new Exception("密码必须为8-16位");
        }

        // 检查是否已注册
        if (userRepository.findByEmail(email) != null) {
            throw new Exception("邮箱已注册");
        }

        long totalSpace = getTotalSpaceFromConfig();

        // 保存用户信息到数据库
        Users user = new Users();
        user.setEmail(email);
        user.setPassword(password);
        user.setNickName(name);
        user.setTotalSpace(totalSpace);
        user.setUsedSpace(0L);
        userRepository.save(user);
        userRepository.flush();
        log.info("注册成功：{}", user);
    }

    private long getTotalSpaceFromConfig() {
        try {
            Optional<SysConfig> config = Optional.ofNullable(sysConfigRepository.findByConfigKey(USER_TOTAL_SPACE_KEY));
            if (config.isPresent()) {
                String spaceValue = config.get().getConfigValue();
                return Long.parseLong(spaceValue.trim());
            }

            log.warn("未找到用户总空间配置{}，使用默认值: {}字节",
                    USER_TOTAL_SPACE_KEY, DEFAULT_TOTAL_SPACE);
            return DEFAULT_TOTAL_SPACE;
        } catch (NumberFormatException e) {
            log.error("用户总空间配置值格式错误，使用默认值", e);
            return DEFAULT_TOTAL_SPACE;
        } catch (Exception e) {
            log.error("获取用户总空间配置失败，使用默认值", e);
            return DEFAULT_TOTAL_SPACE;
        }
    }
}
