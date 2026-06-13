package com.zhipin.service.impl;

import com.zhipin.dto.ChangePasswordRequest;
import com.zhipin.dto.LoginRequest;
import com.zhipin.dto.LoginResponse;
import com.zhipin.dto.LoginResponse.UserInfo;
import com.zhipin.dto.RegisterRequest;
import com.zhipin.dto.ResetPasswordRequest;
import com.zhipin.dto.UpdateProfileRequest;
import com.zhipin.entity.Employer;
import com.zhipin.entity.Jobseeker;
import com.zhipin.mapper.EmployerMapper;
import com.zhipin.mapper.JobseekerMapper;
import com.zhipin.security.JwtUtil;
import com.zhipin.service.SmsService;
import com.zhipin.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.concurrent.ThreadLocalRandom;

@Service
public class UserServiceImpl implements UserService {

    private static final String[] NICKNAME_PREFIX = {
        "追风的", "快乐的", "阳光的", "勇敢的", "聪明的", "勤奋的", "灵动的", "温暖的", "闪亮的", "温柔的"
    };
    private static final String[] NICKNAME_SUFFIX = {
        "小松鼠", "蒲公英", "向日葵", "大白鹅", "小猫咪", "小蘑菇", "大白兔", "小海豚", "小熊猫", "小狐狸", "独角兽", "小刺猬", "小黄鸭", "小蜜蜂", "小考拉"
    };

    private final JobseekerMapper jobseekerMapper;
    private final EmployerMapper employerMapper;
    private final SmsService smsService;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(JobseekerMapper jobseekerMapper, EmployerMapper employerMapper, 
                          SmsService smsService, JwtUtil jwtUtil, PasswordEncoder passwordEncoder) {
        this.jobseekerMapper = jobseekerMapper;
        this.employerMapper = employerMapper;
        this.smsService = smsService;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        String token;
        UserInfo info;

        if ("employer".equals(request.getRole())) {
            Employer emp = employerMapper.findByPhoneSingle(request.getPhone());
            if (emp == null) throw new RuntimeException("企业账号不存在");
            if (emp.getStatus() == 0) throw new RuntimeException("账号已被禁用");
            if (!passwordEncoder.matches(request.getPassword(), emp.getPassword())) throw new RuntimeException("密码错误");
            token = jwtUtil.generateToken(emp.getId(), emp.getPhone(), "employer");
            info = buildEmployerUserInfo(emp);
        } else {
            Jobseeker seeker = jobseekerMapper.findByPhoneSingle(request.getPhone());
            if (seeker == null) throw new RuntimeException("用户不存在");
            if (seeker.getStatus() == 0) throw new RuntimeException("账号已被禁用");
            if (!passwordEncoder.matches(request.getPassword(), seeker.getPassword())) throw new RuntimeException("密码错误");
            token = jwtUtil.generateToken(seeker.getId(), seeker.getPhone(), "jobseeker");
            info = buildJobseekerUserInfo(seeker);
        }

        return new LoginResponse(token, info);
    }

    @Override
    public void register(RegisterRequest request) {
        if (!smsService.verifyCode(request.getPhone(), "register", request.getSmsCode())) {
            throw new RuntimeException("短信验证码错误或已过期");
        }

        if ("employer".equals(request.getRole())) {
            if (!employerMapper.findByPhone(request.getPhone()).isEmpty()) {
                throw new RuntimeException("手机号已被注册");
            }
            if (!StringUtils.hasText(request.getCompanyName())) throw new RuntimeException("企业名称不能为空");
            if (!StringUtils.hasText(request.getCreditCode())) throw new RuntimeException("统一社会信用代码不能为空");

            Employer emp = new Employer();
            emp.setPhone(request.getPhone());
            emp.setPassword(passwordEncoder.encode(request.getPassword()));
            emp.setCompanyName(request.getCompanyName());
            emp.setCreditCode(request.getCreditCode());
            emp.setStatus(1);
            emp.setDeleted(0);
            employerMapper.insert(emp);
        } else {
            if (!jobseekerMapper.findByPhone(request.getPhone()).isEmpty()) {
                throw new RuntimeException("手机号已被注册");
            }

            String randomNickname = generateNickname();
            Jobseeker seeker = new Jobseeker();
            seeker.setPhone(request.getPhone());
            seeker.setPassword(passwordEncoder.encode(request.getPassword()));
            seeker.setNickname(randomNickname);
            seeker.setGender("未知");
            seeker.setCity("北京");
            seeker.setStatus(1);
            seeker.setDeleted(0);
            jobseekerMapper.insert(seeker);
        }
    }

    @Override
    public UserInfo updateProfile(UpdateProfileRequest request) {
        String role = request.getRole();
        if (role == null) {
            // 尝试从已有数据判断角色
            Employer emp = employerMapper.findById(request.getId());
            if (emp != null) role = "employer";
            else role = "jobseeker";
        }

        if ("employer".equals(role)) {
            Employer emp = employerMapper.findById(request.getId());
            if (emp == null) throw new RuntimeException("企业账号不存在");

            if (StringUtils.hasText(request.getPhone())) emp.setPhone(request.getPhone());
            if (request.getEmail() != null) emp.setEmail(request.getEmail());
            if (request.getAvatar() != null) emp.setAvatar(request.getAvatar());
            if (request.getCompanyName() != null) emp.setCompanyName(request.getCompanyName());
            if (request.getCreditCode() != null) emp.setCreditCode(request.getCreditCode());
            if (request.getIndustry() != null) emp.setIndustry(request.getIndustry());
            if (request.getScale() != null) emp.setScale(request.getScale());
            if (request.getCompanyCity() != null) emp.setCity(request.getCompanyCity());
            if (request.getAddress() != null) emp.setAddress(request.getAddress());
            if (request.getDescription() != null) emp.setDescription(request.getDescription());
            if (request.getContactName() != null) emp.setContactName(request.getContactName());
            if (request.getContactPosition() != null) emp.setContactPosition(request.getContactPosition());
            if (request.getWebsite() != null) emp.setWebsite(request.getWebsite());
            if (request.getLogo() != null) emp.setLogo(request.getLogo());
            employerMapper.update(emp);

            return buildEmployerUserInfo(emp);
        } else {
            Jobseeker seeker = jobseekerMapper.findById(request.getId());
            if (seeker == null) throw new RuntimeException("用户不存在");

            if (StringUtils.hasText(request.getPhone())) seeker.setPhone(request.getPhone());
            if (request.getEmail() != null) seeker.setEmail(request.getEmail());
            if (request.getAvatar() != null) seeker.setAvatar(request.getAvatar());
            if (request.getNickname() != null) seeker.setNickname(request.getNickname());
            if (request.getGender() != null) seeker.setGender(request.getGender());
            if (request.getCity() != null) seeker.setCity(request.getCity());
            if (request.getBio() != null) seeker.setBio(request.getBio());
            jobseekerMapper.update(seeker);

            return buildJobseekerUserInfo(seeker);
        }
    }

    @Override
    public void changePassword(ChangePasswordRequest request) {
        String role = request.getRole();
        if ("employer".equals(role)) {
            Employer emp = employerMapper.findById(request.getId());
            if (emp == null) throw new RuntimeException("企业账号不存在");
            if (!passwordEncoder.matches(request.getOldPassword(), emp.getPassword())) throw new RuntimeException("当前密码错误");
            if (request.getOldPassword().equals(request.getNewPassword())) throw new RuntimeException("新密码不能与当前密码相同");
            employerMapper.updatePassword(emp.getId(), passwordEncoder.encode(request.getNewPassword()));
        } else {
            Jobseeker seeker = jobseekerMapper.findById(request.getId());
            if (seeker == null) throw new RuntimeException("用户不存在");
            if (!passwordEncoder.matches(request.getOldPassword(), seeker.getPassword())) throw new RuntimeException("当前密码错误");
            if (request.getOldPassword().equals(request.getNewPassword())) throw new RuntimeException("新密码不能与当前密码相同");
            jobseekerMapper.updatePassword(seeker.getId(), passwordEncoder.encode(request.getNewPassword()));
        }
    }

    @Override
    public void resetPassword(ResetPasswordRequest request) {
        // 校验验证码
        if (!smsService.verifyCode(request.getPhone(), "reset", request.getSmsCode())) {
            throw new RuntimeException("短信验证码错误或已过期");
        }

        if ("employer".equals(request.getRole())) {
            Employer emp = employerMapper.findByPhoneSingle(request.getPhone());
            if (emp == null) throw new RuntimeException("该手机号未注册企业账号");
            employerMapper.updatePassword(emp.getId(), passwordEncoder.encode(request.getNewPassword()));
        } else {
            Jobseeker seeker = jobseekerMapper.findByPhoneSingle(request.getPhone());
            if (seeker == null) throw new RuntimeException("该手机号未注册求职者账号");
            jobseekerMapper.updatePassword(seeker.getId(), passwordEncoder.encode(request.getNewPassword()));
        }
    }

    private UserInfo buildJobseekerUserInfo(Jobseeker s) {
        UserInfo info = new UserInfo();
        info.setId(s.getId());
        info.setPhone(s.getPhone());
        info.setEmail(s.getEmail());
        info.setAvatar(s.getAvatar());
        info.setRole("jobseeker");
        info.setNickname(s.getNickname());
        info.setGender(s.getGender());
        info.setCity(s.getCity());
        info.setBio(s.getBio());
        return info;
    }

    private UserInfo buildEmployerUserInfo(Employer e) {
        UserInfo info = new UserInfo();
        info.setId(e.getId());
        info.setPhone(e.getPhone());
        info.setEmail(e.getEmail());
        info.setAvatar(e.getAvatar());
        info.setRole("employer");
        info.setCompanyName(e.getCompanyName());
        info.setCreditCode(e.getCreditCode());
        info.setIndustry(e.getIndustry());
        info.setScale(e.getScale());
        info.setCompanyCity(e.getCity());
        info.setAddress(e.getAddress());
        info.setDescription(e.getDescription());
        info.setContactName(e.getContactName());
        info.setContactPosition(e.getContactPosition());
        info.setWebsite(e.getWebsite());
        info.setLogo(e.getLogo());
        return info;
    }

    private String generateNickname() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        String prefix = NICKNAME_PREFIX[random.nextInt(NICKNAME_PREFIX.length)];
        String suffix = NICKNAME_SUFFIX[random.nextInt(NICKNAME_SUFFIX.length)];
        int num = random.nextInt(100, 1000);
        return prefix + suffix + num;
    }
}
