package cn.xiaofuge.types.common;

/**
 * 认证上下文（ThreadLocal）
 * <p>
 * 由 trigger 层鉴权拦截器在请求入口写入身份，供后续 case/domain 层
 * 做用户隔离与资源归属校验（替代前端直传 userId 的不可信来源）。
 * 双通道身份：人类用户（JWT）写 userId；外部 Agent/Bot（X-Bot-Token）写 botId，
 * 两者互斥。请求结束必须调用 remove() 防止线程池复用导致的上下文泄漏。
 */
public final class AuthContext {

    private AuthContext() {
    }

    private static final ThreadLocal<String> USER_ID = new ThreadLocal<>();

    private static final ThreadLocal<String> BOT_ID = new ThreadLocal<>();

    public static void setUserId(String userId) {
        USER_ID.set(userId);
    }

    public static String getUserId() {
        return USER_ID.get();
    }

    /** Bot 通道鉴权通过后写入（与 userId 互斥） */
    public static void setBotId(String botId) {
        BOT_ID.set(botId);
    }

    public static String getBotId() {
        return BOT_ID.get();
    }

    public static void remove() {
        USER_ID.remove();
        BOT_ID.remove();
    }

}
