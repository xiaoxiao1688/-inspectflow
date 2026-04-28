package com.xiaoxiao1688.inspectflow;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.xiaoxiao1688.inspectflow")
public class InspectFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(InspectFlowApplication.class, args);
    }
}
