package com.campus.workstudy;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.campus.workstudy.modules.**.mapper")
public class WorkStudyApplication {

    public static void main(String[] args) {
        SpringApplication.run(WorkStudyApplication.class, args);
    }
}
