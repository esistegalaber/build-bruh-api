package com.egalaber.buildbruh;

import com.egalaber.buildbruh.core.aop.LoggingAspect;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import({LoggingAspect.class})
public class BuildBruhApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(BuildBruhApiApplication.class, args);
    }
}
