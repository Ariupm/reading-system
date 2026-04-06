package com.reading.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.reading.system.entity.User;
import com.reading.system.mapper.UserMapper;
import com.reading.system.service.UserService;
import com.reading.system.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 用户服务实现类
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Autowired
    private JwtUtil jwtUtil;

    private BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public boolean register(User user) {
        // 检查用户名是否已存在
        if (findByUsername(user.getUsername()) != null) {
            return false;
        }

        // 加密密码
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole("USER");
        user.setStatus(1);

        return this.save(user);
    }

    @Override
    public String login(String username, String password) {
        User user = findByUsername(username);
        if (user == null || user.getStatus() == 0) {
            return null;
        }

        // 验证密码 - 兼容明文密码和 BCrypt 加密密码
        boolean passwordMatch = false;
        if (user.getPassword().equals(password)) {
            passwordMatch = true;
        } else if (passwordEncoder.matches(password, user.getPassword())) {
            passwordMatch = true;
        }

        if (passwordMatch) {
            // 生成 JWT token
            return jwtUtil.generateToken(user.getId(), user.getUsername());
        }

        return null;
    }

    @Override
    public User findByUsername(String username) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username);
        return this.getOne(wrapper);
    }

    @Override
    public boolean updateUserInfo(User user) {
        // 使用 UpdateWrapper 确保所有字段都能被更新
        UpdateWrapper<User> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", user.getId());

        // 只更新传入的字段
        if (user.getNickname() != null) {
            wrapper.set("nickname", user.getNickname());
        }
        if (user.getEmail() != null) {
            wrapper.set("email", user.getEmail());
        }
        if (user.getPhone() != null) {
            wrapper.set("phone", user.getPhone());
        }
        if (user.getBio() != null) {
            wrapper.set("bio", user.getBio());
        }
        if (user.getAvatar() != null) {
            wrapper.set("avatar", user.getAvatar());
        }

        return this.update(wrapper);
    }

    @Override
    public boolean changePassword(Long userId, String oldPassword, String newPassword) {
        User user = this.getById(userId);
        if (user == null) {
            return false;
        }

        // 验证旧密码 - 兼容明文密码和 BCrypt 加密密码
        boolean passwordMatch = false;
        if (passwordEncoder.matches(oldPassword, user.getPassword())) {
            passwordMatch = true;
        } else if (user.getPassword().equals(oldPassword)) {
            // 明文密码
            passwordMatch = true;
        }

        if (!passwordMatch) {
            return false;
        }

        // 更新密码
        user.setPassword(passwordEncoder.encode(newPassword));
        return this.updateById(user);
    }
}
