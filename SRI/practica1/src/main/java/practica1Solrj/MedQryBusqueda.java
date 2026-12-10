package practica1Solrj;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.apache.solr.common.SolrDocumentList;

public class MedQryBusqueda {

	public static void main(String[] args) throws IOException, SolrServerException {
		
		HttpSolrClient solr = new HttpSolrClient.Builder("http://localhost:8983/solr/corpus").build();
		
		BufferedReader br = new BufferedReader(new FileReader("src/main/resources/MED.QRY"));
		PrintWriter pw = new PrintWriter(new FileWriter("src/main/resources/resultados_consultas.txt"));
		
		String linea;
		String idConsulta = null;
		String texto = "";
		
		while ((linea = br.readLine()) != null) {
			linea = linea.trim();

			if (linea.startsWith(".I")) {
				// Si ya teníamos una consulta anterior almacenada, la procesamos y lanzamos
				if (idConsulta != null) {
					procesarYGuardarConsulta(solr, idConsulta, texto, pw);
				}
				// Guardamos el nuevo ID de la consulta y limpiamos el texto
				idConsulta = linea.substring(2).trim();
				texto = "";
			} else if (linea.equals(".W")) {
				// Ignoramos la etiqueta .W
			} else {
				texto += linea + " ";
			}
		}
		
		if (idConsulta != null) {
			procesarYGuardarConsulta(solr, idConsulta, texto, pw);
		}

		br.close();
		pw.close();
		System.out.println("Proceso terminado.");
	}
	
	private static void procesarYGuardarConsulta(HttpSolrClient solr, String idConsulta, String texto, PrintWriter pw) throws SolrServerException, IOException
	{
		String textoLimpio = texto.replaceAll("[^a-zA-Z0-9\\s]", " ").trim();
		String[] palabras = textoLimpio.split("\\s+");
		
		// Tomamos únicamente las primeras 5 palabras (o las que tenga si son menos)
		String cincoPalabras = "";
		int limite = Math.min(5, palabras.length);
		for (int i = 0; i < limite; i++) {
			cincoPalabras += palabras[i] + " ";
		}
		cincoPalabras = cincoPalabras.trim();
		
		SolrQuery query = new SolrQuery();
		query.setQuery("text:(" + cincoPalabras + ")");
		query.setFields("id", "text"); // Solicitamos el ID del documento y su texto
		query.setRows(10); // Limitamos a 10 resultados por consulta para que sea legible

		// Lanzamos la consulta
		QueryResponse rsp = solr.query(query);
		SolrDocumentList docs = rsp.getResults();
		
		// Escribimos los resultados en el fichero de texto de forma ordenada
		pw.println("==================================================");
		pw.println("CONSULTA " + idConsulta + " (Palabras: " + cincoPalabras + ")");
		pw.println("Total de documentos encontrados: " + docs.getNumFound());
		pw.println("==================================================");

		for (int i = 0; i < docs.size(); i++) {
			SolrDocument doc = docs.get(i);
			pw.println("  Resultado " + (i + 1) + ":");
			pw.println("  - ID de documento: " + doc.getFieldValue("id"));
			pw.println("  - Contenido: " + doc.getFieldValue("text"));
			pw.println("--------------------------------------------------");
		}
		pw.println("\n");
	}
}