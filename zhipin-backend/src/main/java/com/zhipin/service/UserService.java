package com.zhipin.service;

import com.zhipin.dto.ChangePasswordRequest;
import com.zhipin.dto.LoginRequest;
import com.zhipin.dto.LoginResponse;
import com.zhipin.dto.RegisterRequest;
import com.zhipin.dto.ResetPasswordRequest;
import com.zhipin.dto.UpdateProfileRequest;
import com.zhipin.dto.LoginResponse.UserInfo;

public interface UserService {

    LoginResponse login(LoginRequest request);

    void register(RegisterRequest request);

    UserInfo updateProfile(UpdateProfileRequest request);

    void changePassword(ChangePasswordRequest request);

    void resetPassword(ResetPasswordRequest request);
}
