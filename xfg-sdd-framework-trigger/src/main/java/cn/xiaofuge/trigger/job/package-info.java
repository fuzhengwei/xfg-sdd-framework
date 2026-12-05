/**
 * 任务服务，可以选择使用 Spring 默认提供的 Schedule https://bugstack.cn/md/road-map/quartz.html
 * <p>
 * 本模块任务声明在此装配（实现 wrench task-job 的 ITaskDataProvider），
 * 实际业务逻辑收口在 case 层（如 cases/trade/task/TradeTaskCaseService）。
 */
package cn.xiaofuge.trigger.job;
