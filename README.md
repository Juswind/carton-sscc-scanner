# Carton SSCC Scanner — Mobile Warehouse Intake & XML Integration Utility

An Android mobile application built to replace expensive, proprietary handheld RF barcode scanners in warehouse and freight forwarding operations—capturing **GS1-128 / Code-128 SSCC** carton labels, local scan timestamps, and cargo condition status into structured **`<CartonScan>` XML** payloads for instant ERP/WMS/EDI integration.

---

## Business Problem & Functional Context

In warehouse receiving, cross-docking, and freight consolidation hubs, carton-level SSCC (Serial Shipping Container Code) tracking often relies on dedicated hardware scanners or manual clipboard tallying. When handheld devices are unavailable, damaged, or limited in number during peak receiving hours, teams fall back to manual data entry—causing delays in **EDI 856 (ASN)** generation, missed damage exceptions, and inventory discrepancies.

As a **Senior Business Analyst**, I designed and built **Carton SSCC Scanner** to solve this operational bottleneck using standard Android smartphones: combining real-time barcode capture, exception handling for damaged labels, and instant XML payload generation in a clean, zero-training operator workflow.

---

## End-to-End Functional Workflow

1. **Batch Reference Setup (`1. PO Number / Reference Number`):** Operator enters the Purchase Order, Shipment Reference, or Booking ID once for the batch.
2. **Barcode Capture (`Scan Carton SSCC Barcode`):** Uses **CameraX + Google ML Kit** to scan GS1-128 / Code-128 SSCC barcodes in real time.
3. **Manual Fallback for Unreadable Labels:** If a carton label is torn, wet, or smudged, the operator can type the 18-digit SSCC manually without breaking the receiving flow.
4. **Automated Timestamp & Condition Logging:** Captures local ISO-8601 device date/time automatically and lets the operator flag cargo condition (`Normal` or `Damaged`).
5. **Instant `<CartonScan>` XML Generation & Transmission:** Builds a clean UTF-8 XML payload ready for immediate sharing via Android Share Sheet (WhatsApp, Teams, Gmail, Google Drive), clipboard copy, or HTTP POST webhook into middleware/ERP systems.
6. **PO-Preserving Batch Loop (`Next`):** Clears the scanned SSCC and resets condition for the next carton while retaining the active PO/Reference Number for rapid multi-carton scanning.

---

## Sample Output Payload (`<CartonScan>` XML)

```xml
<?xml version="1.0" encoding="UTF-8"?>
<CartonScan>
    <PONumber>Test PO 0001</PONumber>
    <SSCCNumber>]C100990000100000001862</SSCCNumber>
    <ScanTimestamp>2026-12-01T11:01:51</ScanTimestamp>
    <Condition>Normal</Condition>
</CartonScan>




---

## Tech Stack

* **Language & UI:** Kotlin, Jetpack Compose (Android)
* **Multimodal AI Engine:** Google AI Studio / Gemini Multimodal API (Structured JSON Outputs)
* **Domain Focus:** Container Yard QA, Freight Forwarding Operations, Cargo Loss Prevention
