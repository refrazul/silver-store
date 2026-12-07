package com.silverstore.notification;

import com.silverstore.order.entity.CustomerOrder;
import com.silverstore.order.entity.OrderItem;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Genera los mensajes y enlaces wa.me. Hoy el envío lo hace una persona desde WhatsApp Business;
 * el mismo punto servirá para integrar la API de WhatsApp Business más adelante.
 */
@Component
public class WhatsAppMessageBuilder {

    private static final Locale MX = Locale.forLanguageTag("es-MX");

    /** Mensaje que el cliente envía a la tienda al registrar su solicitud. */
    public String orderRequest(String storeName, CustomerOrder order) {
        StringBuilder sb = new StringBuilder();
        sb.append("Hola ").append(storeName).append(", quiero solicitar el pedido *")
                .append(order.getOrderNumber()).append("*:\n\n");
        for (OrderItem i : order.getItems()) {
            sb.append("• ").append(i.getQuantity()).append(" x ").append(i.getProductName());
            if (i.getVariantDescription() != null && !"Única".equals(i.getVariantDescription())) {
                sb.append(" (").append(i.getVariantDescription()).append(")");
            }
            sb.append(" — ").append(money(i.getLineTotal())).append("\n");
        }
        sb.append("\n*Total: ").append(money(order.getTotal())).append("*\n");
        if (order.getCustomer() != null) {
            sb.append("Nombre: ").append(order.getCustomer().getFullName()).append("\n");
        }
        if (order.getCustomerNotes() != null && !order.getCustomerNotes().isBlank()) {
            sb.append("Notas: ").append(order.getCustomerNotes()).append("\n");
        }
        sb.append("\n¿Me confirman disponibilidad?");
        return sb.toString();
    }

    /** Mensaje que el personal envía al cliente según el estado del pedido. */
    public String statusUpdate(String storeName, CustomerOrder order) {
        String name = order.getCustomer() == null ? "" : " " + order.getCustomer().getFullName();
        String n = order.getOrderNumber();
        return switch (order.getStatus()) {
            case PENDING -> "Hola" + name + ", recibimos tu pedido " + n + ". En breve confirmamos disponibilidad.";
            case CONFIRMED -> "Hola" + name + ", tu pedido " + n + " está confirmado y apartado. Total: "
                    + money(order.getTotal()) + ". Te avisamos cuando esté listo.";
            case PREPARING -> "Hola" + name + ", estamos preparando tu pedido " + n + ".";
            case READY -> "Hola" + name + ", tu pedido " + n + " está listo para recoger en " + storeName
                    + ". Total a pagar: " + money(order.getTotal()) + ".";
            case COMPLETED -> "¡Gracias por tu compra" + name + "! Pedido " + n + " entregado. Esperamos que lo disfrutes.";
            case CANCELLED -> "Hola" + name + ", tu pedido " + n + " fue cancelado"
                    + (order.getCancellationReason() == null ? "." : ": " + order.getCancellationReason());
            case EXPIRED -> "Hola" + name + ", tu solicitud " + n + " expiró. Si aún te interesa, con gusto te ayudamos.";
        };
    }

    /** Enlace wa.me; devuelve null si no hay número válido. */
    public String link(String phone, String text) {
        if (phone == null) return null;
        String digits = phone.replaceAll("\\D", "");
        if (digits.length() == 10) digits = "52" + digits; // número nacional MX
        if (digits.length() < 11) return null;
        return "https://wa.me/" + digits + "?text=" + URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
    }

    static String money(BigDecimal amount) {
        NumberFormat f = NumberFormat.getCurrencyInstance(MX);
        return f.format(amount);
    }
}
