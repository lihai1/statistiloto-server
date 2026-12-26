package com.statistiloto.server.controller;

import com.google.protobuf.Timestamp;
import com.statistiloto.lottery.v1.GetLatestDrawRequest;
import com.statistiloto.lottery.v1.GetLatestDrawResponse;
import com.statistiloto.lottery.v1.LotteryServiceGrpc;
import com.statistiloto.server.security.SecurityConfig;
import com.statistiloto.server.service.LotteryClientService;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** GET /api/generate/latest-draw, against a real gRPC server on a local port. */
@WebMvcTest(GenerateController.class)
@Import({SecurityConfig.class, LotteryClientService.class, LatestDrawTest.FakeLottery.class})
@TestPropertySource(properties = {
    "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost/auth/realms/statistiloto/protocol/openid-connect/certs",
    "spring.security.oauth2.resourceserver.jwt.audiences=statistiloto-ui"
})
class LatestDrawTest {

    /** The draw the fake lottery service holds; null means an empty archive. */
    private static GetLatestDrawResponse draw;
    private static Server server;

    @TestConfiguration
    static class FakeLottery {
        @Bean(destroyMethod = "shutdownNow")
        ManagedChannel lotteryGrpcChannel() throws IOException {
            server = NettyServerBuilder.forPort(0).addService(new LotteryServiceGrpc.LotteryServiceImplBase() {
                @Override
                public void getLatestDraw(GetLatestDrawRequest req, StreamObserver<GetLatestDrawResponse> out) {
                    if (draw == null) {
                        out.onError(Status.NOT_FOUND.withDescription("the archive has no draws").asRuntimeException());
                        return;
                    }
                    out.onNext(draw);
                    out.onCompleted();
                }
            }).build().start();
            return NettyChannelBuilder.forAddress("localhost", server.getPort()).usePlaintext().build();
        }
    }

    @AfterAll
    static void stopServer() {
        server.shutdownNow();
    }

    @Autowired
    MockMvc mockMvc;

    @Test
    void returns_the_newest_draw_with_a_plain_date() throws Exception {
        draw = GetLatestDrawResponse.newBuilder()
            .setDrawNumber(3941)
            .setDrawDate(Timestamp.newBuilder().setSeconds(Instant.parse("2026-06-30T00:00:00Z").getEpochSecond()))
            .addAllNumbers(List.of(5, 7, 24, 31, 34, 37))
            .setStrong(4)
            .build();

        mockMvc.perform(get("/api/generate/latest-draw").with(jwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.drawNumber").value(3941))
            .andExpect(jsonPath("$.drawDate").value("2026-06-30"))
            .andExpect(jsonPath("$.numbers", contains(5, 7, 24, 31, 34, 37)))
            .andExpect(jsonPath("$.strong").value(4));
    }

    @Test
    void returns_404_when_the_archive_is_empty() throws Exception {
        draw = null;
        mockMvc.perform(get("/api/generate/latest-draw").with(jwt())).andExpect(status().isNotFound());
    }

    @Test
    void requires_a_login() throws Exception {
        mockMvc.perform(get("/api/generate/latest-draw")).andExpect(status().isUnauthorized());
    }
}
