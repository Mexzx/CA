package com.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StringField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

public class CreateIndex
{
        public static void main(String[] args) throws IOException
    {
        Analyzer analyzer = new StandardAnalyzer();
        Directory directory = FSDirectory.open(Paths.get("./index"));
        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        config.setOpenMode(IndexWriterConfig.OpenMode.CREATE);
        
        IndexWriter iwriter = new IndexWriter(directory, config);  

        List<Document> docs = parseCranfield();
        for (Document doc : docs) {
            iwriter.addDocument(doc);
        }
        iwriter.close();
        directory.close();
    }


    private static List<Document> parseCranfield() throws IOException {
        List<Document> docs = new ArrayList<>();
        Path filePath = Paths.get("cran.all.1400");
        List<String> lines = Files.readAllLines(filePath);
        StringBuilder title = new StringBuilder();
        StringBuilder author = new StringBuilder();
        StringBuilder b = new StringBuilder();
        StringBuilder abst = new StringBuilder();
        
        int docId = -1;
        String currentSection = "";
        
        for(String line : lines){
            line = line.trim();
            if (line.startsWith(".I")){
                if (docId != -1){
                    Document newDoc = new Document();
                    newDoc.add(new StringField("id", String.valueOf(docId), Field.Store.YES));
                    newDoc.add(new TextField("title", title.toString(), Field.Store.YES));
                    newDoc.add(new TextField("author", author.toString(), Field.Store.YES));
                    newDoc.add(new TextField("content", (title.toString() + " " + abst.toString()).trim(), Field.Store.YES));
                    newDoc.add(new TextField("b", b.toString(), Field.Store.YES));
                    newDoc.add(new TextField("abstract", abst.toString(), Field.Store.YES));
                    docs.add(newDoc);
                }
                docId = Integer.parseInt(line.substring(2).trim());
                title.setLength(0);
                author.setLength(0);
                b.setLength(0);
                abst.setLength(0);
            }
            else if (line.matches("\\.[TABW]")) {
                currentSection = line;
            }
            else {
                if (currentSection.equals(".T")){
                    title.append(line).append(" ");
                }
                if (currentSection.equals(".A")){
                    author.append(line).append(" ");
                }
                if (currentSection.equals(".B")){
                    b.append(line).append(" ");
                }
                if (currentSection.equals(".W")){
                    abst.append(line).append(" ");
                }
            }
        }
        return docs;
    }
}