package br.com.autocare.autocare.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthController {

	@GetMapping("/health")
	public Map<String, String> health() {
		Map<String, String> response = new LinkedHashMap<>();
		response.put("status", "OK");
		response.put("application", "AutoCare");
		return response;
	}
}
