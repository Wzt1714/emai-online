package online.wangzetong.email;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("online.wangzetong.email.mapper")
public class EmaiOnlineApplication {
    public static void main(String[] args) {
        SpringApplication.run(EmaiOnlineApplication.class, args);
    }
}
