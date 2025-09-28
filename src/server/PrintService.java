package server;

import java.io.IOException;
import java.rmi.Remote;
import java.rmi.RemoteException;

public interface PrintService extends Remote {
    public String logIn(String encryptedUsername, String encryptedPassword) throws IOException;
    public void logOut(String userToken) throws RemoteException;
    public boolean print(String filename, String printer, String userToken) throws RemoteException;
    public String queue(String printer, String userToken) throws RemoteException;
    public boolean topQueue(String printer, int job, String userToken) throws RemoteException;
    public boolean start(String userToken) throws RemoteException;
    public boolean stop(String userToken) throws RemoteException;
    public boolean restart(String userToken) throws RemoteException;
    public String status(String printer, String userToken) throws RemoteException;
    public String readConfig(String parameter, String userToken) throws RemoteException;
    public boolean setConfig(String parameter, String value, String userToken) throws RemoteException;
}
