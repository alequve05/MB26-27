package com.ejemplo.controller;

import com.ejemplo.service.SolrSearchService;
import org.apache.solr.client.solrj.SolrServerException;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/query")
@CrossOrigin(origins = "*")
public class SolrQueryController {

    private final SolrSearchService searchService;

    public SolrQueryController(SolrSearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping
    public List<?> query(@RequestParam("q") String query) throws SolrServerException, IOException {
        return searchService.search(query);
    }
    
    @GetMapping("/rag")
    public Map<String, String> queryRag(@RequestParam("q") String query) {
        String respuesta = searchService.askRag(query);
        return Collections.singletonMap("answer", respuesta);
    }
}
