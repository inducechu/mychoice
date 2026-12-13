package com.induce.questionsservice.config

import com.induce.universityservice.grpc.UniversityInternalServiceGrpc
import com.induce.userservice.grpc.UserInternalServiceGrpc
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.grpc.client.GrpcChannelFactory

@Configuration(proxyBeanMethods = false)
class GrpcClientConfig {
    @Bean
    fun userStub(channels: GrpcChannelFactory): UserInternalServiceGrpc.UserInternalServiceBlockingStub =
        UserInternalServiceGrpc.newBlockingStub(channels.createChannel("user-service"))

    @Bean
    fun universityStub(channels: GrpcChannelFactory): UniversityInternalServiceGrpc.UniversityInternalServiceBlockingStub =
        UniversityInternalServiceGrpc.newBlockingStub(channels.createChannel("university-service"))
}
