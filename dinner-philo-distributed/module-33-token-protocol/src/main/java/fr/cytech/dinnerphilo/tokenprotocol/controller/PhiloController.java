package fr.cytech.dinnerphilo.tokenprotocol.controller;

import fr.cytech.dinnerphilo.tokenprotocol.dto.OkDto;
import fr.cytech.dinnerphilo.tokenprotocol.dto.TokenRequestDto;
import fr.cytech.dinnerphilo.tokenprotocol.dto.TokenTransferDto;
import fr.cytech.dinnerphilo.tokenprotocol.service.PhilosopherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/philo")
public class PhiloController {

    @Autowired
    private PhilosopherService philosopherService;

    @PostMapping("/ask")
    public String ask(@RequestBody TokenRequestDto dto) {
        philosopherService.askFork(dto.getTargetForkId(), dto.getLogicalTs());
        return "ask sent";
    }

    @PostMapping("/request")
    public String requestFork(@RequestBody TokenRequestDto dto) {
        philosopherService.addRequest(dto);
        return "request accepted";
    }

    @PostMapping("/ok")
    public String receiveOk(@RequestBody OkDto dto) {
        philosopherService.onOkReceive(dto);
        return "ok received";
    }

    @PostMapping("/receive-token")
    public String receiveToken(@RequestBody TokenTransferDto dto) {
        philosopherService.onTokenArrive(dto);
        return "token received";
    }
}

