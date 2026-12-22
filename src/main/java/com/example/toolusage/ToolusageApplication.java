package com.example.toolusage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;

import java.net.URI;
import java.net.http.*;
import java.util.Map;

@SpringBootApplication
public class ToolusageApplication {



		static final String OLLAMA_URL = "http://localhost:11434/api/chat";
		static final String MODEL = "llama3.1";
		static final ObjectMapper mapper = new ObjectMapper();
		static final HttpClient http = HttpClient.newHttpClient();

		// 1. The REAL tool. Your code runs this. The model never runs it.
		static String getOrderStatus(String orderId) {
			Map<String, String> fakeDb = Map.of(
					"ORD-12345", "Shipped, arriving tomorrow",
					"ORD-999", "Delivered on Nov 28");
			return fakeDb.getOrDefault(orderId, "Order not found");
		}

		// 2. The tool schema: this is what the model reads to decide.
		static ArrayNode buildTools() {
			ObjectNode fn = mapper.createObjectNode();
			fn.put("name", "get_order_status");
			fn.put("description",
					"Use this to get the shipping status of an order when the user asks "
							+ "where their order is. Do not use this for refunds or cancellations.");

			ObjectNode params = fn.putObject("parameters");
			params.put("type", "object");
			params.putObject("properties")
					.putObject("order_id")
					.put("type", "string")
					.put("description", "Order ID like ORD-12345");
			params.putArray("required").add("order_id");

			ArrayNode tools = mapper.createArrayNode();
			tools.addObject().put("type", "function").set("function", fn);
			return tools;
		}

		public static void main(String[] args) throws Exception {
			String question = args.length > 0
					? String.join(" ", args)
					: "Mera order ORD-12345 kahan hai?";

			ArrayNode messages = mapper.createArrayNode();
			messages.addObject().put("role", "user").put("content", question);

			ArrayNode tools = buildTools();

			// 3. The loop: keep going until the model stops asking for tools.
			while (true) {
				ObjectNode body = mapper.createObjectNode();
				body.put("model", MODEL);
				body.put("stream", false);
				body.set("messages", messages);
				body.set("tools", tools);

				HttpRequest req = HttpRequest.newBuilder(URI.create(OLLAMA_URL))
						.header("Content-Type", "application/json")
						.POST(HttpRequest.BodyPublishers.ofString(body.toString()))
						.build();

				JsonNode response = mapper.readTree(
						http.send(req, HttpResponse.BodyHandlers.ofString()).body());
				JsonNode assistantMsg = response.get("message");

				// Keep the full assistant turn in history (like Claude's content array).
				messages.add(assistantMsg);

				JsonNode toolCalls = assistantMsg.get("tool_calls");
				if (toolCalls == null || toolCalls.isEmpty()) {
					// No tool requested: this is the final answer.
					System.out.println("Final answer: " + assistantMsg.get("content").asText());
					break;
				}

				// 4. Execute each requested tool and send the result back.
				for (JsonNode call : toolCalls) {
					String name = call.at("/function/name").asText();
					String orderId = call.at("/function/arguments/order_id").asText();
					System.out.println("[Model asked] " + name + "(order_id=" + orderId + ")");

					String result = name.equals("get_order_status")
							? getOrderStatus(orderId)
							: "Unknown tool: " + name;
					System.out.println("[Tool result] " + result);

					ObjectNode toolMsg = messages.addObject();
					toolMsg.put("role", "tool");
					toolMsg.put("tool_name", name);
					toolMsg.put("content", result);
				}
			}
		}
}

