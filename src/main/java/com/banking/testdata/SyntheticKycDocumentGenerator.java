
package com.banking.testdata;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Component
public class SyntheticKycDocumentGenerator {

    private final Path uploadDirectory;

    public SyntheticKycDocumentGenerator(
            @Value("${banking.kyc.upload-dir}") String uploadDir) {

        this.uploadDirectory = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize();
    }

    public String generateDocument(
            String customerName,
            String documentType,
            String documentNumber,
            String documentPurpose) {

        try {
            Files.createDirectories(uploadDirectory);

            String fileName = UUID.randomUUID() + ".png";
            Path destination = uploadDirectory.resolve(fileName)
                    .normalize();

            if (!destination.startsWith(uploadDirectory)) {
                throw new IllegalArgumentException(
                        "Invalid document file path."
                );
            }

            BufferedImage image = new BufferedImage(
                    1200,
                    750,
                    BufferedImage.TYPE_INT_RGB
            );

            Graphics2D graphics = image.createGraphics();

            graphics.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, 1200, 750);

            graphics.setColor(new Color(25, 55, 95));
            graphics.fillRect(0, 0, 1200, 110);

            graphics.setColor(Color.WHITE);
            graphics.setFont(new Font("Arial", Font.BOLD, 32));
            graphics.drawString(
                    "NORTHSTAR BANK - SAMPLE DOCUMENT",
                    55,
                    68
            );

            graphics.setColor(Color.BLACK);
            graphics.setFont(new Font("Arial", Font.BOLD, 30));
            graphics.drawString(
                    documentPurpose,
                    60,
                    190
            );

            graphics.setFont(new Font("Arial", Font.PLAIN, 25));

            graphics.drawString(
                    "Customer Name: " + customerName,
                    60,
                    275
            );

            graphics.drawString(
                    "Document Type: " + documentType,
                    60,
                    345
            );

            graphics.drawString(
                    "Sample Reference: " + documentNumber,
                    60,
                    415
            );

            graphics.drawString(
                    "Purpose: Software testing only",
                    60,
                    485
            );

            graphics.setColor(new Color(190, 35, 35));
            graphics.setFont(new Font("Arial", Font.BOLD, 48));

            graphics.drawString(
                    "SAMPLE - NOT VALID",
                    270,
                    620
            );

            graphics.setColor(Color.GRAY);
            graphics.setFont(new Font("Arial", Font.PLAIN, 19));

            graphics.drawString(
                    "Fictional document. Not issued by any government authority.",
                    60,
                    700
            );

            graphics.dispose();

            boolean written = ImageIO.write(
                    image,
                    "png",
                    destination.toFile()
            );

            if (!written) {
                throw new IOException(
                        "PNG image writer is unavailable."
                );
            }

            return fileName;

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to generate synthetic KYC document.",
                    exception
            );
        }
    }
}
