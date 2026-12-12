package cn.xiaofuge.infrastructure.adapter.repository;

import cn.xiaofuge.domain.auth.adapter.repository.IUserRepository;
import cn.xiaofuge.domain.auth.model.aggregate.UserAggregate;
import cn.xiaofuge.domain.auth.model.valobj.UserStatusEnumVO;
import cn.xiaofuge.infrastructure.dao.IUserDao;
import cn.xiaofuge.infrastructure.dao.IUserSocialBindingDao;
import cn.xiaofuge.infrastructure.dao.po.UserPO;
import cn.xiaofuge.infrastructure.dao.po.UserSocialBindingPO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

/**
 * 用户仓储实现（PO ↔ Entity 手写 builder 转换）
 */
@Slf4j
@Repository
public class UserRepository implements IUserRepository {

    @Resource
    private IUserDao userDao;

    @Resource
    private IUserSocialBindingDao userSocialBindingDao;

    @Override
    public UserAggregate queryByUsername(String username) {
        UserPO userPO = userDao.queryByUsername(username);
        return toAggregate(userPO);
    }

    @Override
    public UserAggregate queryByPhone(String phone) {
        return toAggregate(userDao.queryByPhone(phone));
    }

    @Override
    public UserAggregate queryByEmail(String email) {
        return toAggregate(userDao.queryByEmail(email));
    }

    @Override
    public UserAggregate queryByUserId(String userId) {
        return toAggregate(userDao.queryByUserId(userId));
    }

    @Override
    public java.util.List<UserAggregate> searchByUsernameLike(String keyword, int limit) {
        return userDao.searchByUsernameLike(keyword, limit).stream().map(this::toAggregate).toList();
    }

    @Override
    public UserAggregate queryBySocialOpenId(String platform, String openId) {
        // 绑定表查业务用户ID → 用户表查聚合
        UserSocialBindingPO bindingPO = userSocialBindingDao.queryByPlatformAndOpenId(platform, openId);
        if (bindingPO == null) {
            return null;
        }
        return toAggregate(userDao.queryByUserId(bindingPO.getUserId()));
    }

    @Override
    public String createUser(UserAggregate user) {
        UserPO userPO = UserPO.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .password(user.getPassword())
                .phone(user.getPhone())
                .email(user.getEmail())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .platformLogin(user.getPlatformLogin())
                .status(user.getStatus().getCode())
                .build();
        userDao.insert(userPO);
        return user.getUserId();
    }

    @Override
    public void bindSocialAccount(String userId, String platform, String openId) {
        try {
            userSocialBindingDao.insert(UserSocialBindingPO.builder()
                    .userId(userId)
                    .platform(platform)
                    .openId(openId)
                    .build());
            log.info("社交账号绑定成功. userId={} platform={} openId={}", userId, platform, openId);
        } catch (DuplicateKeyException e) {
            // platform + open_id 唯一约束冲突视为重复绑定，幂等放行
            log.info("社交账号已绑定，幂等跳过. userId={} platform={} openId={}", userId, platform, openId);
        }
    }

    @Override
    public void updateAvatar(String userId, String avatar) {
        userDao.updateAvatar(userId, avatar);
        log.info("用户头像已更新. userId={}", userId);
    }

    @Override
    public java.util.List<String> querySocialPlatforms(String userId) {
        return userSocialBindingDao.queryPlatformsByUserId(userId);
    }

    @Override
    public void updateProfile(String userId, String nickname, String bio) {
        userDao.updateProfile(userId, nickname, bio);
        log.info("用户资料已更新. userId={}", userId);
    }

    @Override
    public void updateEmail(String userId, String email) {
        userDao.updateEmail(userId, email);
        log.info("用户邮箱已更新. userId={} email={}", userId, email);
    }

    @Override
    public void updatePlatformLogin(String userId, String platformLogin) {
        if (null == platformLogin || platformLogin.isBlank()) return;
        userDao.updatePlatformLogin(userId, platformLogin);
        log.info("平台 login 名已同步. userId={} platformLogin={}", userId, platformLogin);
    }

    // ---------------- 内部转换 ----------------

    private UserAggregate toAggregate(UserPO userPO) {
        if (userPO == null) {
            return null;
        }
        return UserAggregate.builder()
                .id(userPO.getId())
                .userId(userPO.getUserId())
                .username(userPO.getUsername())
                .password(userPO.getPassword())
                .phone(userPO.getPhone())
                .email(userPO.getEmail())
                .nickname(userPO.getNickname())
                .avatar(userPO.getAvatar())
                .bio(userPO.getBio())
                .platformLogin(userPO.getPlatformLogin())
                .status(UserStatusEnumVO.valueOfCode(userPO.getStatus()))
                .build();
    }

}
