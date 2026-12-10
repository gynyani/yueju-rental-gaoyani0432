/*
 * 姓名：高亚妮 | 学号：24001010432 | 时间：2026-12-08
 * 启动信息打印：项目起来后在控制台/Run 窗口直接输出可点击的接口文档地址
 */
package com.yueju.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class StartupPrinter implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupPrinter.class);

    private final Environment env;

    public StartupPrinter(Environment env) {
        this.env = env;
    }

    @Override
    public void run(ApplicationArguments args) {
        String port = env.getProperty("server.port", "8080");
        String context = env.getProperty("server.servlet.context-path", "");
        String base = "http://localhost:" + port + context;
        log.info("================ 悦居后端启动完成，点下面的地址就能用 ================");
        log.info("接口测试台（全中文）: {}/doc/index.html", base);
        log.info("接口文档 Swagger UI : {}/swagger-ui/index.html", base);
        log.info("接口 JSON 数据      : {}/v3/api-docs", base);
        log.info("健康检查            : {}/health", base);
        log.info("==================================================================");
    }
}