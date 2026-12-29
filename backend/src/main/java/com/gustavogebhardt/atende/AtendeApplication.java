package com.gustavogebhardt.atende;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulithic;

@Modulithic(systemName = "Atende")
@SpringBootApplication
public class AtendeApplication {

    public static void main(String[] args) {
        SpringApplication.run(AtendeApplication.class, args);
    }
}
