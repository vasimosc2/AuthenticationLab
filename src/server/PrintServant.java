package server;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.ArrayList;

import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.Date;
import java.util.logging.SimpleFormatter;

public class PrintServant extends UnicastRemoteObject implements PrintService {
    private HashMap<String, Printer> printers;
    private HashMap<String,String> configuration;
    private boolean serverStatus;
    // To keep track of authenticated users
    private HashMap<String,String> userTokens;

    // In order to log the actions performed
    private Logger logger = Logger.getLogger("PrinterServerLog");
    private FileHandler fh;

    public PrintServant() throws IOException {
        super();
        Printer p1 = new Printer("Wall-E", new ArrayList<>());
        Printer p2 = new Printer("CleverBot", new ArrayList<>());
        Printer p3 = new Printer("R2-D2", new ArrayList<>());

        printers =  new HashMap<>();
        printers.put("p1", p1);
        printers.put("p2", p2);
        printers.put("p3", p3);

        configuration = new HashMap<>();
        configuration.put("height", "297");
        configuration.put("width", "210");
        configuration.put("color", "Black and White");
        configuration.put("orientation", "Landscape");

        serverStatus = true;

        userTokens = new HashMap<>();

        // Set up the logger for the server
        String timeStamp = new SimpleDateFormat("yyyy.MM.dd.HH.mm.ss").format(new Date());
        fh = new FileHandler("server/logs/PrinterServerLog_" + timeStamp + ".log");
        logger.addHandler(fh);
        SimpleFormatter formatter = new SimpleFormatter();
        fh.setFormatter(formatter);
    }

    /**
     * Method used to avoid undesired request in the print server
     *
     * @param userToken String with the token used for the authenticated user
     * @return          boolean value. true if the user is authenticated AND the server is running,
     *                                 false otherwise
     */
    private boolean checkStatusAndUserToken(String userToken){
        // Check first the user so that unauthenticated users cannot know whether the server is running or not
        if(userTokens.get(userToken) == null){
            logger.warning("User not authenticated. Log in again to use the printer server");
            return false;
        }

        if(!serverStatus){
            logger.info("The printer server is not running now");
            return false;
        }

        return true;
    }

    /**
     * Checks whether the provided info corresponds to an expected user or not. The system file is reviewed in order
     * to find a matching case.
     * The system file saves the users with format username:passwordHashed
     *
     * @param username          String with the username
     * @param passwordHashed    String with the password already hashed
     * @return                  boolean value. true if the user and password is saved in the system file,
     *                                         false otherwise
     */
    private boolean userExists(String username, String passwordHashed) throws IOException {
        // Adding new users to the system file was outside the requested scope so if you want to add new ones
        // just uncomment the next line and paste the value obtained at the end of "server/etc/passwd"
        //System.out.println(username + ":" + passwordHashed);

        // We read all the lines of the system file until we find a matching one. Expected to have a low number of users
        BufferedReader br = new BufferedReader(new FileReader("server/etc/passwd"));
        String[] values;

        String line = br.readLine();
        while(line != null){
            values = line.split(":");
            String usernameRetrieved = values[0];
            String passwordRetrieved = values[1];
            if(username.equals(usernameRetrieved) && passwordHashed.equals(passwordRetrieved)){
                br.close();
                return true;
            }
            line = br.readLine();
        }

        br.close();
        return false;
    }

    @Override
    public String logIn(String encryptedUsername, String encryptedPassword) throws IOException {
        // Decode the username and password of the client
        String username = Encryption.decryptCypherText(encryptedUsername);
        String password = Encryption.decryptCypherText(encryptedPassword);

        if(encryptedUsername == null || encryptedPassword == null){
            logger.severe("Encrypted username " + encryptedUsername + " or encrypted password " +
                    encryptedPassword + " cannot be decoded");
            return null;
        }

        // Encrypt the user password to compare it with those that are stored in the system files
        String passwordHashed = Encryption.secureHash(password);
        if(passwordHashed == null){
            logger.severe("Password hashing could not be performed");
            return null;
        }

        if(userExists(username, passwordHashed)){
            String userToken = Encryption.generateRandomString();
            userTokens.put(userToken, username);
            logger.info(username + " logged in successfully");
            return userToken;
        }
        logger.warning("There was a failed log in attempt from user " + username);
        return null;
    }

    @Override
    public void logOut(String userToken) throws RemoteException {
        // Remove the user token from the list of authenticated users
        String username = userTokens.remove(userToken);
        logger.info(username + " logged out successfully");
    }

    @Override
    public boolean print(String filename, String printer, String userToken) throws RemoteException{
        if(!checkStatusAndUserToken(userToken)){
            return false;
        }

        // Check if the printer exists
        Printer retrievedPrinter = printers.get(printer);
        if(retrievedPrinter == null){
            logger.warning("The printer was not found");
            return false;
        }

        retrievedPrinter.print(filename);
        logger.info("Filename \"" + filename + "\" added to the job queue");
        return true;
    }

    @Override
    public String queue(String printer, String userToken) throws RemoteException {
        if(!checkStatusAndUserToken(userToken)){
            return null;
        }

        // Check if the printer exists
        Printer retrievedPrinter = printers.get(printer);
        if(retrievedPrinter == null){
            logger.warning("The printer was not found");
            return null;
        }

        logger.info("Displayed the job queue of printer " + printer);
        StringBuilder queue = new StringBuilder();
        ArrayList<String> jobs = retrievedPrinter.queue();

        if(jobs.size() == 0){
            return null;
        }

        for (int i = 0; i < jobs.size(); i++) {
            queue.append(i).append("- ").append(jobs.get(i)).append("\n");
        }
        return queue.toString();
    }

    @Override
    public boolean topQueue(String printer, int job, String userToken) throws RemoteException {
        if(!checkStatusAndUserToken(userToken)){
            return false;
        }

        // Check if the printer exists
        Printer retrievedPrinter = printers.get(printer);
        if(retrievedPrinter == null){
            logger.warning("The printer was not found");
            return false;
        }

        if (!retrievedPrinter.topQueue(job)){
            logger.warning("Job number invalid");
            return false;
        }

        logger.info("Job " + job + " moved to the top of the queue in printer" + printer);
        return true;
    }

    @Override
    public boolean start(String userToken) throws RemoteException {
        if(userTokens.get(userToken) == null){
            logger.warning("User not authenticated. Log in again to use the printer server");
            return false;
        }

        if(serverStatus){
            logger.warning("The printer server was already running");
            return false;
        }

        serverStatus = true;
        logger.info("The printer server has been started");
        return true;
    }

    @Override
    public boolean stop(String userToken) throws RemoteException {
        if(userTokens.get(userToken) == null){
            logger.warning("User not authenticated. Log in again to use the printer server");
            return false;
        }

        if(!serverStatus){
            logger.warning("The printer server was already stopped");
            return false;
        }

        serverStatus = false;
        logger.info("The printer server has been stopped");
        return true;
    }

    @Override
    public boolean restart(String userToken) throws RemoteException {
        if(userTokens.get(userToken) == null){
            logger.warning("User not authenticated. Log in again to use the printer server");
            return false;
        }

        if(serverStatus){
            this.stop(userToken);
        }

        for(Printer printer : printers.values()){
            printer.clearQueue();
        }
        logger.info("All the queues have been cleared");

        this.start(userToken);
        return true;
    }

    @Override
    public String status(String printer, String userToken) throws RemoteException {
        if(!checkStatusAndUserToken(userToken)){
            return null;
        }

        // Check if the printer exists
        Printer retrievedPrinter = printers.get(printer);
        if(retrievedPrinter == null){
            logger.warning("The printer was not found");
            return null;
        }

        logger.info("Displayed the status of the printer " + printer);
        return retrievedPrinter.status();
    }

    @Override
    public String readConfig(String parameter, String userToken) throws RemoteException {
        if(!checkStatusAndUserToken(userToken)){
            return null;
        }

        // Check if the parameter exists
        String retrievedValue = configuration.get(parameter);
        if(retrievedValue == null){
            logger.warning("Parameter " + parameter + " is not part of the configuration");
            return null;
        }

        logger.info("Displayed the value of the parameter " + parameter);
        return retrievedValue;
    }

    @Override
    public boolean setConfig(String parameter, String value, String userToken) throws RemoteException {
        if(!checkStatusAndUserToken(userToken)){
            return false;
        }

        // Check if the parameter exists
        String retrievedValue = configuration.get(parameter);
        if(retrievedValue == null){
            logger.warning("Parameter " + parameter + " is not part of the configuration");
            return false;
        }

        logger.info("Updated the value of the parameter " + parameter);
        configuration.put(parameter, value);
        return true;
    }
}
