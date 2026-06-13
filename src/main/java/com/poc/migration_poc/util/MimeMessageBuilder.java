package com.poc.migration_poc.util;


import com.poc.migration_poc.dto.EmailMigrationDto;
import com.poc.migration_poc.exception.MigrationException;
import jakarta.activation.DataHandler;
import jakarta.mail.Message;
import jakarta.mail.*;
import jakarta.mail.internet.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.UnsupportedEncodingException;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Properties;

@Component
@Slf4j
public class MimeMessageBuilder {

    public MimeMessage build(EmailMigrationDto email) {
        try {

            Session session = Session.getDefaultInstance(new Properties(), null);
            MimeMessage mimeMessage = new MimeMessage(session);


            setSubject(mimeMessage, email.getSubject());
            setFrom(mimeMessage, email.getFromAddress(), email.getFromName());
            setRecipients(mimeMessage, email.getToAddresses(),
                    email.getCcAddresses(), email.getBccAddresses());
            setDate(mimeMessage, email);


            boolean hasAttachments = email.getAttachments() != null
                    && !email.getAttachments().isEmpty();

            if (hasAttachments) {
                mimeMessage.setContent(buildMixedMultipart(email));
            } else {
                mimeMessage.setContent(buildAlternativeMultipart(email));
            }

            mimeMessage.saveChanges();
            return mimeMessage;

        } catch (Exception e) {
            throw new MigrationException(
                    "Failed to build MimeMessage for subject '"
                            + email.getSubject() + "': " + e.getMessage(),
                    "MIME_BUILD_ERROR", e);
        }
    }



    private void setSubject(MimeMessage msg, String subject)
            throws MessagingException, UnsupportedEncodingException {

        msg.setSubject(subject != null
                ? MimeUtility.encodeText(subject, "UTF-8", "B") : "(No Subject)");
    }



    private void setFrom(MimeMessage msg, String address, String name)
            throws MessagingException, UnsupportedEncodingException {
        if (address == null || address.isBlank()) {
            msg.setFrom(new InternetAddress("unknown@migration.local", "Unknown Sender"));
            return;
        }
        if (name != null && !name.isBlank()) {
            msg.setFrom(new InternetAddress(address,
                    MimeUtility.encodeText(name, "UTF-8", "B")));
        } else {
            msg.setFrom(new InternetAddress(address));
        }
    }



    private void setRecipients(MimeMessage msg,
                               List<String> toList,
                               List<String> ccList,
                               List<String> bccList) throws MessagingException {
        if (toList != null && !toList.isEmpty()) {
            msg.setRecipients(Message.RecipientType.TO,
                    parseAddresses(toList));
        }
        if (ccList != null && !ccList.isEmpty()) {
            msg.setRecipients(Message.RecipientType.CC,
                    parseAddresses(ccList));
        }
        if (bccList != null && !bccList.isEmpty()) {
            msg.setRecipients(Message.RecipientType.BCC,
                    parseAddresses(bccList));
        }
    }

    private InternetAddress[] parseAddresses(List<String> addresses) {
        return addresses.stream()
                .filter(a -> a != null && !a.isBlank())
                .map(a -> {
                    try { return new InternetAddress(a); }
                    catch (Exception e) { return null; }
                })
                .filter(a -> a != null)
                .toArray(InternetAddress[]::new);
    }



    private void setDate(MimeMessage msg, EmailMigrationDto email)
            throws MessagingException {
        if (email.getReceivedDateTime() != null) {
            msg.setSentDate(Date.from(
                    email.getReceivedDateTime()
                            .toInstant()));
        } else if (email.getSentDateTime() != null) {
            msg.setSentDate(Date.from(
                    email.getSentDateTime()
                            .toInstant()));
        }
    }



    private MimeMultipart buildMixedMultipart(EmailMigrationDto email)
            throws Exception {
        MimeMultipart mixed = new MimeMultipart("mixed");


        MimeBodyPart bodyPart = new MimeBodyPart();
        bodyPart.setContent(buildAlternativeMultipart(email));
        mixed.addBodyPart(bodyPart);


        for (EmailMigrationDto.AttachmentDto attachment : email.getAttachments()) {
            mixed.addBodyPart(buildAttachmentPart(attachment));
        }

        return mixed;
    }



    private MimeMultipart buildAlternativeMultipart(EmailMigrationDto email)
            throws MessagingException {
        MimeMultipart alternative = new MimeMultipart("alternative");


        MimeBodyPart textPart = new MimeBodyPart();
        textPart.setText(
                email.getBodyText() != null ? email.getBodyText() : "", "UTF-8");
        alternative.addBodyPart(textPart);


        if (email.getBodyHtml() != null && !email.getBodyHtml().isBlank()) {
            MimeBodyPart htmlPart = new MimeBodyPart();
            htmlPart.setContent(email.getBodyHtml(), "text/html; charset=UTF-8");
            alternative.addBodyPart(htmlPart);
        }

        return alternative;
    }



    private MimeBodyPart buildAttachmentPart(EmailMigrationDto.AttachmentDto att)
            throws Exception {
        MimeBodyPart part = new MimeBodyPart();


        part.setDataHandler(new DataHandler(
                new jakarta.mail.util.ByteArrayDataSource(
                        att.getContentBytes(),
                        att.getContentType() != null
                                ? att.getContentType()
                                : "application/octet-stream")
        ));

        if (att.isInline() && att.getContentId() != null) {

            part.setHeader("Content-ID", "<" + att.getContentId() + ">");
            part.setDisposition(MimePart.INLINE);
        } else {

            part.setDisposition(MimePart.ATTACHMENT);
        }


        part.setFileName(MimeUtility.encodeText(
                att.getName() != null ? att.getName() : "attachment",
                "UTF-8", "B"));

        return part;
    }
}
