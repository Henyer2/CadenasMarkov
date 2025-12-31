package main;
import modelo.MarkovChainModel;
import vista.MarkovChainView;
import controlador.MarkovChainController;
import javax.swing.SwingUtilities;


/**
 *
 * @author Usuario
 */
public class NewMain {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MarkovChainModel model = new MarkovChainModel();
            MarkovChainView view = new MarkovChainView();
            new MarkovChainController(model, view);
            view.setVisible(true);
        });

    }
    
}
