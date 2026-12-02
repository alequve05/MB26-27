package practica1Solrj;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Locale;

import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.SolrServerException;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.apache.solr.common.SolrDocumentList;

public class MedRelEvaluacion {

	public static void main(String[] args) throws IOException, SolrServerException {
		// TODO Auto-generated method stub

		HttpSolrClient solr = new HttpSolrClient.Builder("http://localhost:8983/solr/corpus").build();
		
		BufferedReader br = new BufferedReader(new FileReader("src/main/resources/MED.QRY"));
		PrintWriter pw = new PrintWriter(new FileWriter("src/main/resources/trec_solr_file.txt"));
		
		String linea;
		String idConsulta = null;
		String texto = "";
		
		// Leemos las consultas del MED.QRY
		while((linea = br.readLine()) != null)
		{
			linea = linea.trim();
			
			if (linea.startsWith(".I"))
			{
				if (idConsulta != null)
					generarFormatoTrec(solr, idConsulta, texto, pw);
				idConsulta = linea.substring(2).trim();
				texto = "";
			} else if (linea.equals(".W")) {
				// Se ignora el W
			} else
				texto += linea + " ";
		}
		
		if (idConsulta != null)
			generarFormatoTrec(solr, idConsulta, texto, pw);
		
		br.close();
		pw.close();
		System.out.println("Fichero generado.");
	}
	
	private static void generarFormatoTrec(HttpSolrClient solr, String idConsulta, String texto, PrintWriter pw)
			throws SolrServerException, IOException {
		// Quitamos los signos y separamos por espacios
		String textoLimpio = texto.replaceAll("[^a-zA-Z0-9\\s]", " ").trim();
		String[] palabras = textoLimpio.split("\\s+");
		
		// Cogemos las primeras 5 palabras
		String cincoPalabras = "";
		int limite = Math.min(5, palabras.length);
		for (int i = 0; i < limite; i++)
		{
			cincoPalabras += palabras[i] + " ";
		}
		cincoPalabras = cincoPalabras.trim();
		
		// Configuramos la consulta a Solr pidiendo id y score
		SolrQuery query = new SolrQuery();
		query.setQuery("text:(" + cincoPalabras + ")");
		query.setFields("id", "score");
		query.setRows(100); // Cantidad de documentos a evaluar
		
		QueryResponse rsp = solr.query(query);
		SolrDocumentList docs = rsp.getResults();
		
		// Recorremos los resultados
		for (int i = 0; i < docs.size(); i++)
		{
			SolrDocument doc = docs.get(i);
			String idDoc = doc.getFieldValue("id").toString();
			
			// Formateamos el score con 6 decimales
			float score = ((Number) doc.getFieldValue("score")).floatValue();
			String scoreFormateado = String.format(Locale.US, "%.6f", score);
			
			pw.println(idConsulta + " Q0 " + idDoc + " " + i + " " + scoreFormateado + " Alejandro");
			System.out.println(idConsulta + " Q0 " + idDoc + " " + i + " " + scoreFormateado + " Alejandro");
		}
	}
	

}
