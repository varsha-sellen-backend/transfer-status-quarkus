package dev.varsha.transferstatus.api;

public class TransferNotFoundException extends RuntimeException {

    private final String transferId;

    public TransferNotFoundException(String transferId) {
        super("No transfer with id '" + transferId + "'");
        this.transferId = transferId;
    }

    public String transferId() {
        return transferId;
    }
}
