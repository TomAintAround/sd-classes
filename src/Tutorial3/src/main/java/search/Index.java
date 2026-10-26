package search;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface Index extends Remote {
    public String takeNext() throws RemoteException;

    public void putNew(String url) throws java.rmi.RemoteException;

    public void addToIndex(String word, String url) throws java.rmi.RemoteException;

    public List<String> searchWord(String word) throws java.rmi.RemoteException;

    public void markProcessed(String url) throws RemoteException;
}
