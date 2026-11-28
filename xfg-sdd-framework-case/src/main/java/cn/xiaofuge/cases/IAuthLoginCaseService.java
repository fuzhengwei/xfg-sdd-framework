package cn.xiaofuge.cases;

import cn.xiaofuge.domain.auth.model.entity.AuthTokenEntity;
import cn.xiaofuge.domain.auth.model.entity.LoginCommandEntity;

/**
 * 认证登录用例服务接口（定义在 cases 根包，脚手架标准命名）
 */
public interface IAuthLoginCaseService {

    /**
     * 统一登录：策略树编排（校验凭据 → 状态检查 → 签发令牌 → 写登录态/日志）
     *
     * @return 双令牌
     */
    AuthTokenEntity login(LoginCommandEntity command);

}
