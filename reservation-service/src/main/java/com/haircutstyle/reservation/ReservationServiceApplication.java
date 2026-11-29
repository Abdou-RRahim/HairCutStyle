package com.haircutstyle.reservation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import com.haircutstyle.availability.grpc.AvailabilityServiceGrpc;
import org.springframework.grpc.client.ImportGrpcClients;

@ImportGrpcClients(
    target = "availability",
    types = AvailabilityServiceGrpc.AvailabilityServiceBlockingStub.class
)
@SpringBootApplication
public class ReservationServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ReservationServiceApplication.class, args);
	}

}
