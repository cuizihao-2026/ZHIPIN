package com.zhipin.controller;

import com.zhipin.common.Result;
import com.zhipin.config.JwtProperties;
import com.zhipin.dto.ChangePasswordRequest;
import com.zhipin.dto.LoginRequest;
import com.zhipin.dto.LoginResponse;
import com.zhipin.dto.LoginResponse.UserInfo;
import com.zhipin.dto.RegisterRequest;
import com.zhipin.dto.ResetPasswordRequest;
import com.zhipin.dto.UpdateProfileRequest;
import com.zhipin.service.UserService;
import com.zhipin.util.RateLimiter;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private JwtProperties jwtProperties;

    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        try {
            userService.register(request);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        // 限流：同一手机号 5 分钟内最多登录失败 5 次
        String rateKey = "login:" + request.getPhone();
        if (!RateLimiter.isAllowed(rateKey, 5, 300)) {
            int wait = RateLimiter.getRemainingSeconds(rateKey, 300);
            return Result.error("登录尝试次数过多，请 " + wait + " 秒后重试");
        }

        try {
            LoginResponse loginResponse = userService.login(request);

            Cookie cookie = new Cookie("token", loginResponse.getToken());
            cookie.setHttpOnly(true);
            cookie.setSecure(false);
            cookie.setPath("/");
            cookie.setMaxAge((int) (jwtProperties.getExpiration() / 1000));
            cookie.setAttribute("SameSite", "Lax");
            response.addCookie(cookie);

            loginResponse.setToken(null);

            return Result.success(loginResponse);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletResponse response) {
        Cookie cookie = new Cookie("token", "");
        cookie.setHttpOnly(true);
        cookie.setSecure(false);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);
        return Result.success();
    }

    @PutMapping("/profile")
    public Result<UserInfo> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        try {
            UserInfo userInfo = userService.updateProfile(request);
            return Result.success(userInfo);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        try {
            userService.changePassword(request);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/reset-password")
    public Result<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        // 限流：同一手机号 5 分钟内最多重置 3 次
        String rateKey = "reset:" + request.getPhone();
        if (!RateLimiter.isAllowed(rateKey, 3, 300)) {
            int wait = RateLimiter.getRemainingSeconds(rateKey, 300);
            return Result.error("操作过于频繁，请 " + wait + " 秒后重试");
        }

        try {
            userService.resetPassword(request);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}
