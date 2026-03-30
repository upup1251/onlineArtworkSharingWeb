package com.upupup.onlineartsharingweb;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.concurrent.Callable;

@SpringBootApplication
@MapperScan("com.upupup.onlineartsharingweb.mapper")
@EnableScheduling
public class OnlineArtSharingWebApplication {
   public static void main(String[] args) {
                SpringApplication.run(OnlineArtSharingWebApplication.class, args);

    }
}
