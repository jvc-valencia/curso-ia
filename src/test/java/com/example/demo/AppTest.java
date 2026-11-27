package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import io.burt.jmespath.JmesPath;
import io.burt.jmespath.gson.GsonRuntime;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

class AppTest {

	@Test
	void jsoupParseaHtml() {
		Document doc = Jsoup.parse("<html><body><h1>Hola</h1></body></html>");
		assertEquals("Hola", doc.selectFirst("h1").text());
	}

	@Test
	void jmesPathConsultaJson() {
		JmesPath<JsonElement> jmespath = new GsonRuntime();
		JsonElement input = JsonParser.parseString("{\"items\":[{\"name\":\"a\"},{\"name\":\"b\"}]}");
		JsonElement result = jmespath.compile("items[1].name").search(input);
		assertEquals("b", result.getAsString());
	}

}
