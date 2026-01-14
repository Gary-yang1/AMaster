package com.example.apimgmt.config;

import com.example.apimgmt.entity.SubsystemEntity;
import com.example.apimgmt.entity.SystemEntity;
import com.example.apimgmt.repository.SubsystemRepository;
import com.example.apimgmt.repository.SystemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;

@Configuration
@Profile("dev")
@RequiredArgsConstructor
public class DevDataInitializer implements CommandLineRunner {
    private final SystemRepository systemRepository;
    private final SubsystemRepository subsystemRepository;

    @Override
    public void run(String... args) {
        boolean hasAny = !systemRepository.findAll(PageRequest.of(0, 1)).isEmpty();
        if (hasAny) {
            return;
        }

        SystemEntity s1 = new SystemEntity();
        s1.setName("订单系统");
        s1.setBaseUrl("http://localhost:9001");
        s1.setVersion("v1");
        s1.setDescription("示例订单系统");
        systemRepository.save(s1);

        SystemEntity s2 = new SystemEntity();
        s2.setName("用户系统");
        s2.setBaseUrl("http://localhost:9002");
        s2.setVersion("v1");
        s2.setDescription("示例用户系统");
        systemRepository.save(s2);

        SubsystemEntity ss11 = new SubsystemEntity();
        ss11.setSystem(s1);
        ss11.setName("订单查询子系统");
        ss11.setVersion("v1");
        ss11.setDescription("查询订单相关接口");
        subsystemRepository.save(ss11);

        SubsystemEntity ss12 = new SubsystemEntity();
        ss12.setSystem(s1);
        ss12.setName("订单支付子系统");
        ss12.setVersion("v1");
        ss12.setDescription("订单支付相关接口");
        subsystemRepository.save(ss12);

        SubsystemEntity ss21 = new SubsystemEntity();
        ss21.setSystem(s2);
        ss21.setName("用户信息子系统");
        ss21.setVersion("v1");
        ss21.setDescription("用户基本信息接口");
        subsystemRepository.save(ss21);

        SubsystemEntity ss22 = new SubsystemEntity();
        ss22.setSystem(s2);
        ss22.setName("用户安全子系统");
        ss22.setVersion("v1");
        ss22.setDescription("用户安全和登录接口");
        subsystemRepository.save(ss22);
    }
}
