package com.gymtrack.config;

import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.config.annotation.WsConfigurerAdapter;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

/**
 * Bootstraps the SOAP stack: it registers the message dispatcher servlet under
 * /ws and publishes the WSDL generated from the payments schema.
 */
@EnableWs
@Configuration
public class WebServiceConfig extends WsConfigurerAdapter {

    private static final String SOAP_TARGET_NAMESPACE = "http://gymtrack.com/soap/payments";

    @Bean
    public ServletRegistrationBean<MessageDispatcherServlet> messageDispatcherServlet(ApplicationContext ctx) {
        MessageDispatcherServlet dispatcher = new MessageDispatcherServlet();
        dispatcher.setApplicationContext(ctx);
        dispatcher.setTransformWsdlLocations(true);
        return new ServletRegistrationBean<>(dispatcher, "/ws/*");
    }

    @Bean(name = "payments")
    public DefaultWsdl11Definition paymentsWsdl11Definition(XsdSchema paymentsSchema) {
        DefaultWsdl11Definition definition = new DefaultWsdl11Definition();
        definition.setPortTypeName("PaymentServicePort");
        definition.setLocationUri("/ws");
        definition.setTargetNamespace(SOAP_TARGET_NAMESPACE);
        definition.setSchema(paymentsSchema);
        return definition;
    }

    @Bean
    public XsdSchema paymentsSchema() {
        return new SimpleXsdSchema(new ClassPathResource("xsd/payments.xsd"));
    }
}
