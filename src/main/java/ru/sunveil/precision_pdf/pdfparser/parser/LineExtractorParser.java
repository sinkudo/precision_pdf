package ru.sunveil.precision_pdf.pdfparser.parser;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.sunveil.precision_pdf.pdfparser.config.ExtractionConfig;
import ru.sunveil.precision_pdf.pdfparser.model.*;
import ru.sunveil.precision_pdf.pdfparser.parser.pdfbox.AbstractPdfBoxParser;
import ru.sunveil.precision_pdf.pdfparser.parser.pdfbox.LineExtractionEngine;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class LineExtractorParser extends AbstractPdfBoxParser {
    protected ExtractionConfig extractionConfig;
    private static final Logger logger = LoggerFactory.getLogger(LineExtractorParser.class);

    public LineExtractorParser() {
    }

    @Override
    public PdfDocument parse(File pdfFile, ExtractionConfig config) throws IOException {
        validateFile(pdfFile);
        this.extractionConfig = config != null ? config : new ExtractionConfig();

        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PdfDocument pdfDocument = new PdfDocument();
            pdfDocument.setFilename(pdfFile.getName());
            pdfDocument.setTotalPages(document.getNumberOfPages());
            if (extractionConfig.isExtractMetadata()) {
                pdfDocument.setMetadata(extractMetadata(document));
            }

            List<PdfPage> pages = new ArrayList<>();
            List<TextLine> allLines = extractTextLines(document);
            List<Word> allWords = extractWords(document);

            for (int pageNum = 1; pageNum <= document.getNumberOfPages(); pageNum++) {
                PDPage pdPage = document.getPage(pageNum - 1);
                PdfPage page = new PdfPage();
                page.setPageNumber(pageNum);
                page.setWidth(pdPage.getMediaBox().getWidth());
                page.setHeight(pdPage.getMediaBox().getHeight());

                int finalPageNum = pageNum;
                page.setTextLines(allLines.stream().filter(l -> l.getPageNumber() == finalPageNum).toList());
                page.setWords(allWords.stream().filter(w -> w.getPageNumber() == finalPageNum).toList());

                pages.add(page);
            }

            pdfDocument.setPages(pages);
            return pdfDocument;
        }
    }

    @Override
    public List<TextLine> extractTextLines(PDDocument document) throws IOException {
        LineExtractionEngine engine = new LineExtractionEngine();
        List<TextLine> allLines = new ArrayList<>();
        int totalPages = document.getNumberOfPages();

        for (int pageNumber = 1; pageNumber <= totalPages; pageNumber++) {
            allLines.addAll(engine.extractLines(document, pageNumber, pageNumber));
        }
        return allLines;
    }

    @Override
    public List<Word> extractWords(PDDocument document) throws IOException {
        LineExtractionEngine engine = new LineExtractionEngine();
        List<Word> allWords = new ArrayList<>();
        int totalPages = document.getNumberOfPages();

        for (int pageNumber = 1; pageNumber <= totalPages; pageNumber++) {
            allWords.addAll(engine.extractWords(document, pageNumber, pageNumber));
        }
        return allWords;
    }

    @Override
    public List<Table> extractTables(PDDocument document) throws IOException {
        return new ArrayList<>();
    }

    @Override
    public List<PdfTextChunk> extractTextChunks(PDDocument document) throws IOException {
        return new ArrayList<>();
    }

    @Override
    public List<PdfImage> extractImages(PDDocument document) throws IOException {
        return new ArrayList<>();
    }

    @Override
    public List<PdfImage> extractImagesFromPage(PDDocument document, int pageNumber) throws IOException {
        return new ArrayList<>();
    }

    @Override
    public boolean supportsImageExtraction() {
        return false;
    }
}

