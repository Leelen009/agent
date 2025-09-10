package com.example.agent.agent;

/**
 * 代理执行状态
 */
public enum AgentState {
    /**
     * 空闲
     */
    IDLE,

    /**
     * 运行中
     */
    RUNNING,

    /**
     * 已完成
     */
    FINISHED,

    /**
     * 错误
     */
    ERROR
}
