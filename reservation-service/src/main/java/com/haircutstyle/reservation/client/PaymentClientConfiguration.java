package com.haircutstyle.reservation.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.transport.http.HttpUrlConnectionMessageSender;

import java.time.Duration;

@Configuration
public class PaymentClientConfiguration {

    @Bean
    Jaxb2Marshaller paymentMarshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setContextPath(
                "com.haircutstyle.reservation.client.soap.contract"
        );
        return marshaller;
    }

    @Bean
    WebServiceTemplate paymentWebServiceTemplate(
            Jaxb2Marshaller paymentMarshaller,
            @Value("${haircutstyle.services.payment.endpoint}")
            String paymentEndpoint,
            @Value("${haircutstyle.services.payment.connect-timeout}")
            Duration connectTimeout,
            @Value("${haircutstyle.services.payment.read-timeout}")
            Duration readTimeout) {

        WebServiceTemplate template = new WebServiceTemplate();
        template.setMarshaller(paymentMarshaller);
        template.setUnmarshaller(paymentMarshaller);
        template.setDefaultUri(paymentEndpoint);

        HttpUrlConnectionMessageSender messageSender =
                new HttpUrlConnectionMessageSender();
        messageSender.setConnectionTimeout(connectTimeout);
        messageSender.setReadTimeout(readTimeout);

        template.setMessageSender(messageSender);
        return template;
    }
}