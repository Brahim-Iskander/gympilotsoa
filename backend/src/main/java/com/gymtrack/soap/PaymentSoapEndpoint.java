package com.gymtrack.soap;

import java.util.Optional;

import javax.xml.parsers.DocumentBuilderFactory;

import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.gymtrack.dto.VoucherDtos.VoucherValidationResponse;
import com.gymtrack.dto.payment.D17ConfigResponse;
import com.gymtrack.model.User;
import com.gymtrack.repository.UserRepository;
import com.gymtrack.service.D17PaymentService;
import com.gymtrack.service.VoucherService;

/**
 * SOAP entry point that exposes the payment-related operations over /ws.
 * Each handler builds its response document manually to keep the contract
 * aligned with the XSD definitions.
 */
@Endpoint
public class PaymentSoapEndpoint {

    private static final String PAYMENTS_NS = "http://gymtrack.com/soap/payments";

    private final VoucherService voucherService;
    private final D17PaymentService d17PaymentService;
    private final UserRepository userRepository;

    public PaymentSoapEndpoint(VoucherService voucherService,
                               D17PaymentService d17PaymentService,
                               UserRepository userRepository) {
        this.voucherService = voucherService;
        this.d17PaymentService = d17PaymentService;
        this.userRepository = userRepository;
    }

    @PayloadRoot(namespace = PAYMENTS_NS, localPart = "ValidateVoucherRequest")
    @ResponsePayload
    public Element handleValidateVoucher(@RequestPayload Element request) throws Exception {
        String code = readChildText(request, "voucherCode");
        double amount = Double.parseDouble(readChildText(request, "orderAmount"));

        VoucherValidationResponse validation = voucherService.validateVoucher(code, amount);

        Document xmlDoc = newDocument();
        Element resp = xmlDoc.createElementNS(PAYMENTS_NS, "ValidateVoucherResponse");

        addChild(xmlDoc, resp, "valid", String.valueOf(validation.valid()));
        addChild(xmlDoc, resp, "message", validation.message());
        addChild(xmlDoc, resp, "discountType", validation.discountType() != null ? validation.discountType() : "");
        addChild(xmlDoc, resp, "discountValue", String.valueOf(validation.discountValue()));
        addChild(xmlDoc, resp, "discountAmount", String.valueOf(validation.discountAmount()));
        addChild(xmlDoc, resp, "finalAmount", String.valueOf(validation.finalAmount()));

        return resp;
    }

    @PayloadRoot(namespace = PAYMENTS_NS, localPart = "GetD17ConfigRequest")
    @ResponsePayload
    public Element handleGetD17Config(@RequestPayload Element request) throws Exception {
        D17ConfigResponse cfg = d17PaymentService.getConfig();

        Document xmlDoc = newDocument();
        Element resp = xmlDoc.createElementNS(PAYMENTS_NS, "GetD17ConfigResponse");

        addChild(xmlDoc, resp, "phoneNumber", cfg.phoneNumber());
        addChild(xmlDoc, resp, "recipientName", cfg.recipientName());
        addChild(xmlDoc, resp, "instructions", cfg.instructions());
        addChild(xmlDoc, resp, "slaHours", String.valueOf(cfg.slaHours()));
        addChild(xmlDoc, resp, "currency", cfg.currency());

        return resp;
    }

    @PayloadRoot(namespace = PAYMENTS_NS, localPart = "VerifyMembershipRequest")
    @ResponsePayload
    public Element handleVerifyMembership(@RequestPayload Element request) throws Exception {
        String userId = readChildText(request, "userId");

        Document xmlDoc = newDocument();
        Element resp = xmlDoc.createElementNS(PAYMENTS_NS, "VerifyMembershipResponse");

        Optional<User> maybeUser = userRepository.findById(userId);
        if (maybeUser.isEmpty()) {
            addChild(xmlDoc, resp, "active", "false");
            addChild(xmlDoc, resp, "plan", "");
            addChild(xmlDoc, resp, "expiresAt", "");
            addChild(xmlDoc, resp, "message", "User not found");
        } else {
            User user = maybeUser.get();
            String tier = user.getMembershipTier();
            boolean active = tier != null && !tier.isBlank() && !"FREE".equalsIgnoreCase(tier);
            addChild(xmlDoc, resp, "active", String.valueOf(active));
            addChild(xmlDoc, resp, "plan", tier != null ? tier : "FREE");
            addChild(xmlDoc, resp, "expiresAt",
                    user.getMembershipExpiresAt() != null ? user.getMembershipExpiresAt().toString() : "");
            addChild(xmlDoc, resp, "message", active ? "Active membership" : "No active membership");
        }

        return resp;
    }

    private Document newDocument() throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
    }

    private String readChildText(Element parent, String tag) {
        NodeList nodes = parent.getElementsByTagNameNS(PAYMENTS_NS, tag);
        if (nodes.getLength() == 0) {
            nodes = parent.getElementsByTagName(tag);
        }
        return nodes.getLength() > 0 ? nodes.item(0).getTextContent() : "";
    }

    private void addChild(Document doc, Element parent, String name, String value) {
        Element child = doc.createElementNS(PAYMENTS_NS, name);
        child.setTextContent(value != null ? value : "");
        parent.appendChild(child);
    }
}
