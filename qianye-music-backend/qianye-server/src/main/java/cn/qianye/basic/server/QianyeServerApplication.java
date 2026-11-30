package cn.qianye.basic.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 项目的启动类
 *
 *
 */
@SuppressWarnings("SpringComponentScan") // 忽略 IDEA 无法识别 ${qianye.info.base-package}
@SpringBootApplication(scanBasePackages = {"${qianye.info.base-package}.server", "${qianye.info.base-package}.module"})
public class QianyeServerApplication {

    public static void main(String[] args) {

        SpringApplication.run(QianyeServerApplication.class, args);
//        new SpringApplicationBuilder(QianyeServerApplication.class)
//                .applicationStartup(new BufferingApplicationStartup(20480))
//                .run(args);

    }

}
