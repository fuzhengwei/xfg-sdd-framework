package cn.xiaofuge.domain.im.adapter.port;

/**
 * IM 接入凭证 Port（domain 定义、infrastructure 实现承载介质）
 * <p>
 * ws 票据语义：一次性、短时效（60s）、用后即焚；具体存储（Redis）由实现决定。
 */
public interface IImAccessPort {

    /**
     * 为登录用户签发一次性 WS 握手票据
     *
     * @param userId 用户ID
     * @return 票据字符串
     */
    String issueWsTicket(String userId);

}
