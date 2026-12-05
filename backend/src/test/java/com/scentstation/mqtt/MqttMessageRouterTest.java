package com.scentstation.mqtt;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.scentstation.contract.*;
import com.scentstation.entity.Machine;
import com.scentstation.repository.MachineRepository;
import org.junit.jupiter.api.*;
import org.springframework.context.ApplicationEventPublisher;
import java.time.Instant;
import java.util.Optional;
import java.nio.charset.StandardCharsets;
import static org.mockito.Mockito.*;
class MqttMessageRouterTest {
    ApplicationEventPublisher publisher;
    MqttMessageRouter router;
    @BeforeEach void setup(){
        publisher=mock(ApplicationEventPublisher.class);
        MachineRepository machines=mock(MachineRepository.class);
        Machine machine=new Machine(); machine.setDeviceIdentity("identity-1");
        when(machines.findById(1L)).thenReturn(Optional.of(machine));
        router=new MqttMessageRouter(new ObjectMapper(),publisher,machines);
    }
    void send(String channel,String fields){ sendRaw(channel, "{\"machineId\":1,\"deviceIdentity\":\"identity-1\",\"timestamp\":\""+Instant.now()+"\","+fields+"}"); }
    void sendRaw(String channel,String json){router.route("scentstation/1/"+channel,json.getBytes(StandardCharsets.UTF_8));}
    @Test void heartbeat(){send("status","\"type\":\"HEARTBEAT\"");verify(publisher).publishEvent(any(Heartbeat.class));}
    @Test void ack(){send("event","\"type\":\"DISPENSE_ACK\",\"commandId\":\"c1\"");verify(publisher).publishEvent(any(DeviceAck.class));}
    @Test void telemetry(){send("status","\"type\":\"TELEMETRY\",\"sensorType\":\"TEMP\",\"sensorValue\":25,\"unit\":\"C\"");verify(publisher).publishEvent(any(Telemetry.class));}
    @Test void result(){send("event","\"type\":\"DISPENSE_RESULT\",\"commandId\":\"c1\",\"status\":\"SUCCESS\",\"volumeDispensedMl\":0.5");verify(publisher).publishEvent(any(DeviceResult.class));}
    @Test void fault(){send("event","\"type\":\"DEVICE_FAULT\",\"eventCode\":\"LOW_FLUID\",\"severity\":\"WARNING\",\"message\":\"low\"");verify(publisher).publishEvent(any(DeviceFault.class));}
    @Test void wrongId(){sendRaw("status","{\"machineId\":2}");verifyNoInteractions(publisher);}
    @Test void wrongIdentity(){sendRaw("status","{\"machineId\":1,\"deviceIdentity\":\"wrong\"}");verifyNoInteractions(publisher);}
    @Test void invalidJson(){sendRaw("status","not-json");verifyNoInteractions(publisher);}
    @Test void stale(){sendRaw("status","{\"machineId\":1,\"deviceIdentity\":\"identity-1\",\"timestamp\":\"2000-01-01T00:00:00Z\",\"type\":\"HEARTBEAT\"}");verifyNoInteractions(publisher);}
    @Test void missingCommand(){send("event","\"type\":\"DISPENSE_ACK\"");verifyNoInteractions(publisher);}
    @Test void negativeVolume(){send("event","\"type\":\"DISPENSE_RESULT\",\"commandId\":\"c1\",\"status\":\"SUCCESS\",\"volumeDispensedMl\":-1");verifyNoInteractions(publisher);}
    @Test void disabledGateway(){org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,()->new DisabledMqttGateway().publish(null));}
}
