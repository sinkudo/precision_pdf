package ru.sunveil.precision_pdf.pdfparser.parser.pdfbox;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import ru.sunveil.precision_pdf.pdfparser.model.TextLine;
import ru.sunveil.precision_pdf.pdfparser.model.Word;
import ru.sunveil.precision_pdf.pdfparser.model.core.BoundingBox;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class LineExtractionEngine extends PDFTextStripper {

    private List<TextLine> lines = new ArrayList<>();
    private List<Word> words = new ArrayList<>();
    private List<Word> currentLineWords = new ArrayList<>();
    private StringBuilder currentWordText = new StringBuilder();
    private List<TextPosition> currentWordPositions = new ArrayList<>();
    private float pageHeight;
    private int currentPageNumber;

    public LineExtractionEngine() throws IOException {
        super.setSortByPosition(true);
        super.setShouldSeparateByBeads(false);
    }
    public List<TextLine> extractLines(PDDocument document, int startPage, int endPage) throws IOException {
        setStartPage(startPage);
        setEndPage(endPage);
        this.currentPageNumber = startPage;
        lines.clear();
        words.clear();
        super.getText(document);
        return new ArrayList<>(lines);
    }

    public List<Word> extractWords(PDDocument document, int startPage, int endPage) throws IOException {
        setStartPage(startPage);
        setEndPage(endPage);
        this.currentPageNumber = startPage;
        lines.clear();
        words.clear();
        super.getText(document);
        return new ArrayList<>(words);
    }

    @Override
    protected void startPage(PDPage page) {
        pageHeight = page.getMediaBox().getHeight();
    }

    @Override
    protected void writeString(String text, List<TextPosition> textPositions) {
        for (TextPosition tp : textPositions) {
            String c = tp.getUnicode();
            if (c.isBlank()) {
                finalizeWord();
                continue;
            }
            currentWordText.append(c);
            currentWordPositions.add(tp);
        }
    }

    @Override
    protected void writeLineSeparator() {
        finalizeWord();
        finalizeLine();
    }

    private void finalizeWord() {
        if (currentWordText.isEmpty()) return;
        Word word = new Word();
        word.setText(currentWordText.toString());
        word.setBoundingBox(calculateBoundingBox(currentWordPositions));
        word.setFontName(currentWordPositions.get(0).getFont().getName());
        word.setFontSize(currentWordPositions.get(0).getFontSizeInPt());
        word.setPageNumber(currentPageNumber);
        word.setConfidence(1.0f);

        words.add(word);
        currentLineWords.add(word);
        currentWordText.setLength(0);
        currentWordPositions.clear();
    }

    private void finalizeLine() {
        if (currentLineWords.isEmpty()) return;

        TextLine line = new TextLine();
        line.setWords(new ArrayList<>(currentLineWords));
        line.setPageNumber(currentPageNumber);
        line.setText(String.join(" ", currentLineWords.stream().map(Word::getText).toArray(String[]::new)));
        line.setBoundingBox(calculateLineBoundingBox(currentLineWords));
        line.setLineHeight(calculateLineHeight(currentLineWords));

        lines.add(line);
        currentLineWords.clear();
    }

    private BoundingBox calculateBoundingBox(List<TextPosition> positions) {
        if (positions.isEmpty()) return new BoundingBox(0, 0, 0, 0);
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
        float maxX = Float.MIN_VALUE, maxY = Float.MIN_VALUE;
        for (TextPosition tp : positions) {
            float x = tp.getXDirAdj();
            float y = pageHeight - tp.getYDirAdj();
            float w = tp.getWidthDirAdj();
            float h = tp.getHeightDir();
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            maxX = Math.max(maxX, x + w);
            maxY = Math.max(maxY, y + h);
        }
        return new BoundingBox(minX, minY, maxX - minX, maxY - minY);
    }

    private BoundingBox calculateLineBoundingBox(List<Word> words) {
        if (words.isEmpty()) return new BoundingBox(0, 0, 0, 0);
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
        float maxX = Float.MIN_VALUE, maxY = Float.MIN_VALUE;
        for (Word w : words) {
            BoundingBox b = w.getBoundingBox();
            minX = Math.min(minX, b.getX());
            minY = Math.min(minY, b.getY());
            maxX = Math.max(maxX, b.getX() + b.getWidth());
            maxY = Math.max(maxY, b.getY() + b.getHeight());
        }
        return new BoundingBox(minX, minY, maxX - minX, maxY - minY);
    }

    private float calculateLineHeight(List<Word> words) {
        if (words.isEmpty()) return 0;
        float total = 0;
        for (Word w : words) total += w.getBoundingBox().getHeight();
        return total / words.size();
    }
}
