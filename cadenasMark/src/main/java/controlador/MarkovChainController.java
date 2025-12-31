package controlador;
 
import modelo.MarkovChainModel;
import vista.MarkovChainView;
import javax.swing.JFileChooser;

public class MarkovChainController {
    private MarkovChainModel model;
    private MarkovChainView view;
    
    public MarkovChainController(MarkovChainModel model, MarkovChainView view) {
        this.model = model;
        this.view = view;
        initController();
    }
    
    private void initController() {
        view.setLoadFileListener(e -> loadFile());
        view.setManualInputListener(e -> manualInput());
        view.setComputeListener(e -> compute());
        
        // Este listener se activa al presionar ENTER en el campo de texto del umbral
        view.setThresholdChangeListener(e -> updateThresholdAndRecalculate());
    }
    
    // Método unificado para actualizar umbral y recalcular si es posible
    private void updateThresholdAndRecalculate() {
        try {
            double newThreshold = view.getThresholdValue();
            if (newThreshold <= 0) {
                view.showMessage("El umbral debe ser mayor a 0", "Error");
                return;
            }
            
            // 1. Actualizar el umbral en el modelo
            model.setThreshold(newThreshold);
            
            // 2. MAGIA: Si ya hay una matriz cargada, recalcular automáticamente
            if (model.getTransitionMatrix() != null) {
                compute(); // Reutilizamos el método compute
            } else {
                view.showMessage("Umbral actualizado. Cargue una matriz para calcular.", "Información");
            }
            
        } catch (NumberFormatException ex) {
            view.showMessage("Valor de umbral inválido", "Error");
        }
    }
    
    private void compute() {
        // Validar que tengamos datos antes de calcular
        if (model.getTransitionMatrix() == null) {
            view.showMessage("Primero cargue una matriz", "Advertencia");
            return;
        }
        
        // Ejecutar cálculo
        model.computeSteadyState();
        
        // Actualizar vistas
        view.updateLog(model.getValidationLog());
        
        // NUEVO: Pasar tanto el historial de estados como el de errores a la tabla
        view.displayIterationsTable(model.getIterationHistory(), model.getErrorHistory());
    }

    // ... (Métodos loadFile y manualInput idénticos a la versión anterior corregida)
    private void manualInput() {
        // ... (código de respuesta anterior)
       Object[] result = view.showFullMatrixInputDialog();
        if (result != null) {
             model.setDataManually((double[][])result[0], (double[])result[1]);
             view.updateLog(model.getValidationLog());
             view.displayData(model.getTransitionMatrix(), model.getInitialState());
             // Opcional: Calcular automáticamente al cargar manual
             compute(); 
        }
    }

    private void loadFile() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(view) == JFileChooser.APPROVE_OPTION) {
            String path = chooser.getSelectedFile().getAbsolutePath();

            // 1. Cargar Matriz Grande desde Archivo
            if (model.loadTransitionMatrixFromFile(path)) {
                view.updateLog(model.getValidationLog());

                // 2. Pedir Vector Inicial (Usando input simple o pegado)
                int n = model.getTransitionMatrix().length;

                // Usamos un JTextArea simple para permitir pegar el vector
                String input = javax.swing.JOptionPane.showInputDialog(view, 
                    "Archivo cargado correctamente.\n\n" +
                    "Copie y pegue el VECTOR INICIAL (1 fila de Excel) aquí:\n" +
                    "(Deje vacío para usar distribución uniforme)");

                if (input != null && !input.trim().isEmpty()) {
                    try {
                        // Usamos un método temporal simple para parsear aquí o el de la vista
                        String[] tokens = input.replace(",", ".").trim().split("\\s+");
                        double[] vec = new double[n];
                        for(int i=0; i<n; i++) vec[i] = Double.parseDouble(tokens[i]);

                        model.setInitialState(vec);
                    } catch (Exception ex) {
                        view.showMessage("Error leyendo vector pegado. Se usará uniforme.", "Aviso");
                    }
                }

                // Calcular y mostrar
                view.displayData(model.getTransitionMatrix(), model.getInitialState());
                compute(); 
            } else {
                 view.updateLog(model.getValidationLog());
                 view.showMessage("Error al cargar archivo.", "Error");
            }
        }
    }
}