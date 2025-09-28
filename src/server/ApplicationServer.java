package server;

import java.io.IOException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class ApplicationServer {
    public static void main(String[] args) throws IOException {
        // Create registry on the fly
        Registry registry =LocateRegistry.createRegistry(5099);
        // Register servant
        registry.rebind("PrinterServer", new PrintServant());
    }
}
