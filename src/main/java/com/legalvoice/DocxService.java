package com.legalvoice;

import org.apache.poi.xwpf.usermodel.*;

import java.io.*;

public class DocxService {

    public static void createBlankDocx(File file) throws Exception {

        XWPFDocument document = new XWPFDocument();

        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setAlignment(ParagraphAlignment.BOTH);

        XWPFRun run = paragraph.createRun();
        run.setFontFamily("Times New Roman");
        run.setFontSize(12);

        try (FileOutputStream out = new FileOutputStream(file)) {
            document.write(out);
        }

        document.close();
    }

    public static void appendText(File file, String text) throws Exception {

        FileInputStream fis = new FileInputStream(file);
        XWPFDocument document = new XWPFDocument(fis);

        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setAlignment(ParagraphAlignment.BOTH);

        XWPFRun run = paragraph.createRun();
        run.setFontFamily("Times New Roman");
        run.setFontSize(12);
        run.setText(text);

        fis.close();

        FileOutputStream out = new FileOutputStream(file);
        document.write(out);
        out.close();
        document.close();
    }
}