package com.example;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.queryparser.classic.ParseException;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.Query;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.similarities.BM25Similarity;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

public class QueryIndex
{
	
	// Limit the number of search results we get
	private static int MAX_RESULTS = 50;

	private static List<String> extractQueries() throws IOException {
    List<String> queries = new ArrayList<>();
	Path filePath = Paths.get("cran.qry");
    List<String> lines = Files.readAllLines(filePath);

    StringBuilder currentQuery = new StringBuilder();
    boolean inQuery = false;

    for (String line : lines) {
        line = line.trim();

        if (line.startsWith(".I")) {
            if (currentQuery.length() > 0) {
                queries.add(currentQuery.toString().trim());
                currentQuery.setLength(0);
            }
            inQuery = false;
        }
        else if (line.equalsIgnoreCase(".W")) {
            inQuery = true;
        }
        else if (inQuery) {
            currentQuery.append(line).append(" ");
        }
    }

    if (currentQuery.length() > 0) {
        queries.add(currentQuery.toString().trim());
    }

    System.out.println("Loaded " + queries.size() + " queries");
    return queries;
}

	
	public static void main(String[] args) throws IOException, ParseException
	{
		// Analyzer used by the query parser.
		// Must be the same as the one used when creating the index
		Analyzer analyzer = new StandardAnalyzer();
		
		// Open the folder that contains our search index
		
		// create objects to read and search across the index
		Directory directory = FSDirectory.open(Paths.get("./index"));
		DirectoryReader ireader = DirectoryReader.open(directory);
		IndexSearcher isearcher = new IndexSearcher(ireader);
		isearcher.setSimilarity(new BM25Similarity(1.5f, 0.5f));
		//isearcher.setSimilarity(new ClassicSimilarity());
		
		// Create the query parser. The default search field is "content", but
		// we can use this to search across any field
		QueryParser parser = new QueryParser("content", analyzer);
		
		List<String> queries = extractQueries();
		System.err.println(queries);

		int index = 1;
		try (BufferedWriter writer = new BufferedWriter(new FileWriter("results.txt", false))){
			for(String queryString : queries)
			{
				// trim leading and trailing whitespace from the query
				queryString = queryString.trim();
				queryString = QueryParser.escape(queryString);
				System.out.println(queryString);

				// if the user entered a querystring
				if (queryString.length() > 0)
				{
					// parse the query with the parser
					Query query = parser.parse(queryString);
					// Get the set of results
					ScoreDoc[] hits = isearcher.search(query, MAX_RESULTS).scoreDocs;

					// Print the results
					if (hits.length > 0) {
    					float maxScore = hits[0].score; 
						for (int i = 0; i < hits.length; i++)
						{
							Document hitDoc = isearcher.storedFields().document(hits[i].doc);
							float normalized = (hits[i].score / maxScore) * 4 + 1;
							int scaledScore = Math.round(normalized);
							String line = (index + " Q0 " + hitDoc.get("id") + " " + i + " " + scaledScore + " STANDARD");
							writer.write(line);
							writer.newLine();
						}
					}
				}
				index += 1;
			}
		} 
		catch (IOException e) {}
		
		// close everything and quit
		ireader.close();
		directory.close();
	}
}

