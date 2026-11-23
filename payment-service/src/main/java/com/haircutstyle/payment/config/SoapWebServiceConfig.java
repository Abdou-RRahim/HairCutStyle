
package com.haircutstyle.payment.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.core.io.ClassPathResource;

import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;

@Configuration(proxyBeanMethods = false)
public class SoapWebServiceConfig {

    @Bean(name = "payment")
    public DefaultWsdl11Definition paymentWsdlDefinition(
            XsdSchema paymentSchema) {

        DefaultWsdl11Definition definition =
                new DefaultWsdl11Definition();

        definition.setPortTypeName("PaymentPort");

        definition.setLocationUri("/services");

        definition.setTargetNamespace(
                "http://haircutstyle.com/payment/v1"
        );

        definition.setSchema(paymentSchema);

        return definition;
    }

    @Bean
    public XsdSchema paymentSchema() {

        return new SimpleXsdSchema(
                new ClassPathResource("xsd/payment.xsd")
        );
    }
}
