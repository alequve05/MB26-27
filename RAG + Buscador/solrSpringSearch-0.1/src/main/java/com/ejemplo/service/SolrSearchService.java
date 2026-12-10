package com.ejemplo.service;

import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.apache.solr.common.SolrDocumentList;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import com.ejemplo.dto.DocumentoDTO;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class SolrSearchService {

    private final HttpSolrClient solrClient;
    
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final String RAG_URL = "http://localhost:5000/rag";
    
    public String askRag(String queryString) {
        String q = (queryString == null || queryString.isBlank()) ? "" : queryString.trim();
        if (q.isEmpty()) {
            return "Escribe una consulta para generar una respuesta con RAG.";
        }

        try {
            String jsonBody = objectMapper.writeValueAsString(Collections.singletonMap("query", q));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(RAG_URL))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(120))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return "Error al consultar el servicio RAG (HTTP " + response.statusCode() + ").";
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode answerNode = root.get("answer");
            return (answerNode != null && !answerNode.isNull())
                    ? answerNode.asText()
                    : "El servicio RAG no devolvió una respuesta.";
        } catch (Exception e) {
            return "No se ha podido obtener respuesta del RAG: " + e.getMessage();
        }
    }

    public SolrSearchService(HttpSolrClient solrClient) {
        this.solrClient = solrClient;
    }

    public List<DocumentoDTO> search(String queryString) throws SolrServerException, IOException {
        SolrQuery query = new SolrQuery();
        
        String q = (queryString == null || queryString.isBlank() ? "*:*" : queryString.trim());
        // Si no se escribe "campo:", buscamos en "text" del corpus
        if (!q.contains(":") && !q.equals("*:*"))
        	q = "text:(" + q + ")";
        
        query.setQuery(q);
        query.setFields("id", "text");
        query.setRows(20);
        
        QueryResponse response = solrClient.query(query);
        SolrDocumentList documents = response.getResults();

        List<DocumentoDTO> resultado = new ArrayList<>();
        for (SolrDocument doc : documents) {
            Object idObj = doc.getFieldValue("id");
            String id = idObj != null ? String.valueOf(idObj) : "";
            
            List<String> textos = toStringList(doc.getFieldValue("text"));
            String textoCompleto = (textos != null && !textos.isEmpty()) ? String.join(" ", textos) : "";
            String limpio = textoCompleto.trim().replaceAll("\\s+", " ");
            int indicePunto = limpio.indexOf('.');
            
            String tituloBase;
            String descripcionBase;
            
            if (indicePunto != -1) {
                tituloBase = limpio.substring(0, indicePunto).trim();
                // Quitamos el punto y los posibles puntos o espacios sueltos que sigan al título
                descripcionBase = limpio.substring(indicePunto + 1).replaceAll("^[.\\s]+", "").trim();
            } else {
                tituloBase = limpio;
                descripcionBase = "";
            }

            String titulo = tituloBase.isBlank()
                    ? "Documento " + id
                    //: "[" + id + "] " + capitalizarPrimeraLetra(tituloBase);
                    : capitalizarPrimeraLetra(tituloBase);
            String descripcion = capitalizarPrimeraLetra(descripcionBase);
            
            DocumentoDTO dto = new DocumentoDTO(id, titulo, descripcion);
            resultado.add(dto);
        }

        return resultado;
    }
    
    private String capitalizarPrimeraLetra(String texto) {
        if (texto == null || texto.isBlank()) {
            return texto == null ? "" : texto;
        }
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    // Helper to convert a Solr field value (String or Collection) into ArrayList<String>
    private ArrayList<String> toStringList(Object fieldValue) {
        if (fieldValue == null) {
            return null;
        }
        if (fieldValue instanceof List) {
            List<?> raw = (List<?>) fieldValue;
            ArrayList<String> out = new ArrayList<>();
            for (Object o : raw) {
                if (o != null) out.add(o.toString());
            }
            return out;
        }
        // single value
        return new ArrayList<>(Collections.singletonList(fieldValue.toString()));
    }
    
    
}