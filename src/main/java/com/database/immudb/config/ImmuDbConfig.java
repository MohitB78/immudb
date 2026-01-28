package com.database.immudb.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.codenotary.immudb4j.Entry;
import io.codenotary.immudb4j.ImmuClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class ImmuDbConfig {

    @Bean
    public ImmuClient immuClient() {
        try {
            ImmuClient client = ImmuClient.newBuilder()
                    .withServerUrl("localhost")
                    .withServerPort(3322)
                    .build();
            client.openSession("defaultdb","immudb","immudb");
            try {
                client.createDatabase("auditdb");
            }catch (Exception e){
                if(e.getMessage().equals("UNKNOWN: database already exists")){
                    log.info("Database already exists");
                }else{
                    throw  e;
                }
            }
            client.closeSession();
            client.openSession("auditdb","immudb","immudb");

          /*  byte[] value1 = { 0, 1, 2, 3 };
            byte[] value2 = { 4, 5, 6, 7 };

            client.set("key1", value1);
            client.set("key2", value2);

            List<String> keys = Arrays.asList("key1", "key2");
            List<Entry> entries = client.getAll(keys);

            for (Entry entry : entries) {
                System.out.format("('%s', '%s')\n", new String(entry.getKey()), Arrays.toString(entry.getValue()));
            }

            client.closeSession();*/
            return client;
        } catch (Exception e) {
            throw new RuntimeException("Failed to connect to ImmuDB", e);
        }
    }
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }
}