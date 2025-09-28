package client;

import java.rmi.ConnectException;
import java.rmi.Naming;
import java.rmi.NotBoundException;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;

import server.*;


public class Client {
    private static String userToken = null;

    public static void main(String[] args) throws NotBoundException, IOException {
        // Connection to the Print server
        PrintService service;
        try{
            service = (PrintService) Naming.lookup("rmi://localhost:5099/PrinterServer");
        }
        catch(ConnectException e){
            System.out.println("The printer server connection is down. Contact IT support if the issue persists");
            return;
        }

        BufferedReader inputReader = new BufferedReader(new InputStreamReader(System.in));

        System.out.println("You have entered the printer server\n");
        // User authentication
        while(userToken == null){
            System.out.println("Introduce your username:");
            String username = inputReader.readLine();
            System.out.println("Introduce your password:");
            String password = inputReader.readLine();

            String encryptedUsername = Encryption.encryptString(username);
            String encryptedPassword = Encryption.encryptString(password);
            if(encryptedUsername == null || encryptedPassword == null){
                System.out.println("Printer server not working. Contact IT support if the issue persists");
                return;
            }

            userToken = service.logIn(encryptedUsername, encryptedPassword);
            if(userToken == null){
                System.out.println("Invalid username or password");
            }
        }
        System.out.println("Logging in...");

        // Actions performed by the user
        boolean keepAsking = true;
        while(keepAsking){
            int actionNumber = selectAction(inputReader);
            if(actionNumber >= 0 && actionNumber<=9){
                keepAsking = performAction(actionNumber, service, inputReader);
            }
            else{
                System.out.println("Wrong input - only numeric values from 0 to 9 are accepted");
            }
        }
    }

    /**
     * Displays the available actions and asks the user which one wants to perform.
     *
     * @param inputReader   BufferedReader object used for reading the input of the user
     * @return              int of the action that the user wants to perform
     */
    private static int selectAction(BufferedReader inputReader) throws IOException {
        System.out.println("\nSelect the desired action\n");
        System.out.println("0 - Print");
        System.out.println("1 - Display printer queue job");
        System.out.println("2 - Move job to the top of queue job");
        System.out.println("3 - Start printer server");
        System.out.println("4 - Stop printer server");
        System.out.println("5 - Restart printer server");
        System.out.println("6 - Display printer status");
        System.out.println("7 - Read parameter configuration");
        System.out.println("8 - Set parameter configuration");
        System.out.println("9 - Exit");

        try{
            return Integer.parseInt(inputReader.readLine());
        }
        catch(NumberFormatException e){
            return -1;
        }
    }

    /**
     * Makes one request to the print server given the right input and returns a boolean to indicate if the main program
     * should finish.
     *
     * @param actionNumber  int with the action to be performed
     * @param service       PrintService object
     * @param inputReader   BufferedReader object used for reading the input of the user
     * @return              boolean value. true if new actions need to be requested,
     *                                     false otherwise (the user has logged out)
     */
    private static boolean performAction(int actionNumber, PrintService service, BufferedReader inputReader)
            throws IOException {

        // Extra-info that can be requested to the user
        String printerName;
        String filename;
        int job;
        String parameter;
        String parameterValue;

        switch(actionNumber){
            // Print
            case 0 -> {
                System.out.println("Which printer do you want to use?");
                printerName = inputReader.readLine();
                System.out.println("What filename should be printed?");
                filename = inputReader.readLine();
                if(service.print(filename, printerName, userToken)){
                    System.out.println(filename + " sent to printer " + printerName);
                }
                else{
                    System.out.println("Printer not found");
                }
            }
            // Display printer queue job
            case 1 -> {
                System.out.println("Which printer do you want to check?");
                printerName = inputReader.readLine();
                System.out.println("Requested the queue of printer " + printerName);
                String queue = service.queue(printerName, userToken);
                if(queue != null){
                    System.out.println(queue);
                }
                else{
                    System.out.println("Printer " + printerName + " not found or has no jobs in the queue");
                }
            }
            // Move job to the top of queue job
            case 2 -> {
                System.out.println("Which printer do you want to update?");
                printerName = inputReader.readLine();
                System.out.println("Which job do you want to move at the top?");
                try{
                    job = Integer.parseInt(inputReader.readLine());
                }
                catch(NumberFormatException e){
                    System.out.println("Invalid input. Please introduce only the number of the job the next time");
                    return true;
                }
                if(service.topQueue(printerName, job, userToken)){
                    System.out.println("Job " + job + " requested to be moved at the top");
                }
                else{
                    System.out.println("Printer " + printerName + " or job " + job + " not found");
                }
            }
            // Start printer server
            case 3 -> {
                if(service.start(userToken)){
                    System.out.println("Starting printer server...");
                }
                else{
                    System.out.println("The printer server was already running");
                }
            }
            // Stop printer server
            case 4 -> {
                if(service.stop(userToken)){
                    System.out.println("Stopping printer server...");
                }
                else{
                    System.out.println("The printer server was already stopped");
                }
            }
            // Restart printer server
            case 5 -> {
                System.out.println("Restarting printer server...");
                if(service.restart(userToken)){
                    System.out.println("All the queues have been cleared");
                }
            }
            // Display printer status
            case 6 -> {
                System.out.println("Which printer do you want to check?");
                printerName = inputReader.readLine();
                System.out.println("Requested the status of printer " + printerName);
                String status = service.status(printerName, userToken);
                if(status != null){
                    System.out.println(status);
                    return true;
                }
                System.out.println("Printer " + printerName + " not found");
            }
            // Read parameter configuration
            case 7 -> {
                System.out.println("Which parameter do you wan to check?");
                parameter = inputReader.readLine();
                System.out.println("Requested the value of parameter " + parameter);
                String config = service.readConfig(parameter, userToken);
                if(config != null){
                    System.out.println(config);
                    return true;
                }
                System.out.println("Parameter " + parameter + " is not part of the configuration");
            }
            // Set parameter configuration
            case 8 -> {
                System.out.println("Which parameter do you wan to update?");
                parameter = inputReader.readLine();
                System.out.println("Introduce the new value");
                parameterValue = inputReader.readLine();
                if(service.setConfig(parameter, parameterValue, userToken)){
                    System.out.println("New value " + parameterValue + " for parameter " + parameter + " sent to server ");
                }
                else{
                    System.out.println("Parameter " + parameter + " is not part of the configuration");
                }
            }
            // Exit
            case 9 -> {
                System.out.println("Logging out...");
                service.logOut(userToken);
                userToken = null;
                return false;
            }
        }
        return true;
    }
}