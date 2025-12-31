package modelo;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import java.io.*;
import java.util.*;

public class MarkovChainModel {
    private double[][] transitionMatrix; // La matriz cuadrada (P)
    private double[] initialState;       // La matriz de probabilidad inicial (pi)
    private double threshold = 0.000001;
    private List<String> validationLog = new ArrayList<>();
    private List<double[]> iterationHistory = new ArrayList<>();
    
    
    public void setThreshold(double threshold) { this.threshold = threshold; }
    public double getThreshold() { return threshold; }
    public double[] getInitialState() { return initialState; }
    public double[][] getTransitionMatrix() { return transitionMatrix; }
    public List<String> getValidationLog() { return validationLog; }
    public List<double[]> getIterationHistory() { return iterationHistory; }

    // NUEVO: Lista para guardar el error de cada iteración
    private List<Double> errorHistory = new ArrayList<>();

    // ... (Getters y Setters básicos, loadFromFile, validations igual que antes)

    public List<Double> getErrorHistory() {
        return errorHistory;
    }

    // --- CÁLCULO ACTUALIZADO ---
    public void computeSteadyState() {
        if (transitionMatrix == null) {
            validationLog.add("ERROR: No hay Matriz de Transición cargada.");
            return;
        }

        int n = transitionMatrix.length;
        
        // Determinar estado inicial
        double[] currentPi = (initialState != null) ? initialState.clone() : createUniformState(n);
        
        // Limpiar historiales
        iterationHistory.clear();
        errorHistory.clear();
        
        // La iteración 0 tiene error 0 o 1 (según prefieras, usualmente se deja vacío o 1)
        iterationHistory.add(currentPi.clone());
        errorHistory.add(1.0); // Valor inicial arbitrario para t=0
        
        validationLog.add("\n=== RE-CALCULANDO CON UMBRAL: " + threshold + " ===");
        
        int t = 0;
        double maxDiff;
        
        do {
            double[] nextPi = multiplyVectorByMatrix(currentPi, transitionMatrix);
            
            // Calcular diferencia (Norma infinito)
            maxDiff = 0;
            for (int i = 0; i < n; i++) {
                maxDiff = Math.max(maxDiff, Math.abs(nextPi[i] - currentPi[i]));
            }
            
            currentPi = nextPi;
            t++;
            
            // Guardar datos
            iterationHistory.add(currentPi.clone());
            errorHistory.add(maxDiff);
            
        } while (maxDiff > threshold && t < 10000);
        
        if (t >= 10000) validationLog.add("⚠ Límite de iteraciones alcanzado.");
        else validationLog.add("✓ Convergencia alcanzada en t=" + t);
    }
    // --- CARGA DE DATOS ---

    // 1. Cargar solo la matriz P desde archivo
    public boolean loadTransitionMatrixFromFile(String filepath) {
        validationLog.clear();
        iterationHistory.clear();
        this.initialState = null; // Reseteamos la inicial porque falta definirla

        String extension = filepath.substring(filepath.lastIndexOf(".") + 1).toLowerCase();
        try {
            boolean loaded = false;
            switch (extension) {
                case "csv": loaded = loadFromCSV(filepath); break;
                case "xlsx":
                case "xls": loaded = loadFromExcel(filepath); break;
                case "txt": loaded = loadFromText(filepath); break;
                default: validationLog.add("ERROR: Formato no soportado."); return false;
            }
            return loaded; // Retorna true si cargó y es válida estocásticamente
        } catch (Exception e) {
            validationLog.add("ERROR Crítico: " + e.getMessage());
            return false;
        }
    }

    // 2. Establecer el vector inicial manualmente (La matriz pequeña)
    public boolean setInitialState(double[] initial) {
        this.initialState = initial;
        return validateInitialState(); // Validamos que sume 1
    }

    // 3. Entrada Manual de TODO (Ambas matrices a la vez)
    public boolean setDataManually(double[][] matrixP, double[] vectorPi) {
        validationLog.clear();
        iterationHistory.clear();
        this.transitionMatrix = matrixP;
        this.initialState = vectorPi;
        
        boolean pValid = validateTransitionMatrix();
        boolean piValid = validateInitialState();
        
        return pValid && piValid;
    }
    
    // --- VALIDACIONES TEÓRICAS ---

    private boolean validateTransitionMatrix() {
        if (transitionMatrix == null || transitionMatrix.length == 0) return false;
        int n = transitionMatrix.length;
        
        validationLog.add("--- Validando Matriz de Transición (P) ---");
        // 1. Cuadrada
        for (int i = 0; i < n; i++) {
            if (transitionMatrix[i].length != n) {
                validationLog.add("ERROR: La matriz P no es cuadrada en la fila " + i);
                return false;
            }
        }
        
        // 2. Suma de filas = 1
        boolean valid = true;
        for (int i = 0; i < n; i++) {
            double sum = 0;
            for (double val : transitionMatrix[i]) sum += val;
            
            if (Math.abs(sum - 1.0) >= 0.001) {
                validationLog.add("ERROR: Fila " + i + " suma " + String.format("%.4f", sum) + ". Debe sumar 1.0");
                valid = false;
            }
        }
        if(valid) validationLog.add("✓ Matriz P es válida (Estocástica).");
        return valid;
    }

    private boolean validateInitialState() {
        if (initialState == null) {
            validationLog.add("ADVERTENCIA: No hay vector inicial definido.");
            return false;
        }
        
        validationLog.add("--- Validando Vector Inicial (pi) ---");
        // 1. Dimensión coincide con P
        if (transitionMatrix != null && initialState.length != transitionMatrix.length) {
            validationLog.add("ERROR: El tamaño del vector (" + initialState.length + 
                              ") no coincide con la matriz P (" + transitionMatrix.length + ").");
            return false;
        }

        // 2. Suma = 1 (Teoría de Probabilidad)
        double sum = 0;
        for (double val : initialState) sum += val;
        
        if (Math.abs(sum - 1.0) >= 0.001) {
            validationLog.add("ERROR: El vector inicial suma " + String.format("%.4f", sum) + ". Debe sumar 1.0");
            return false;
        }
        
        validationLog.add("✓ Vector inicial válido (Suma 1).");
        return true;
    }

    // --- CÁLCULO (LÓGICA MATEMÁTICA) ---
    
    
    
    // Pi (1xN) * P (NxN) = Resultado (1xN)
    private double[] multiplyVectorByMatrix(double[] vector, double[][] matrix) {
        int n = vector.length;
        double[] result = new double[n];
        for (int j = 0; j < n; j++) {
            double sum = 0;
            for (int i = 0; i < n; i++) {
                sum += vector[i] * matrix[i][j];
            }
            result[j] = sum;
        }
        return result;
    }
    
    private double[] createUniformState(int n) {
        double[] s = new double[n];
        for(int i=0;i<n;i++) s[i] = 1.0/n;
        return s;
    }

    // --- UTILS DE LECTURA (Resumidos para brevedad, misma lógica anterior) ---
    private boolean loadFromCSV(String p) throws IOException { 
        List<double[]> r = readRows(p, "[,;\\t]+"); 
        return processLoadedData(r, "CSV"); 
    }
    private boolean loadFromText(String p) throws IOException { 
        List<double[]> r = readRows(p, "\\s+"); 
        return processLoadedData(r, "TXT"); 
    }
    
    // Método auxiliar genérico para leer texto
    private List<double[]> readRows(String path, String regex) throws IOException {
        List<double[]> rows = new ArrayList<>();
        try(BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line;
            while((line=br.readLine())!=null) {
                line=line.trim(); if(line.isEmpty()) continue;
                String[] parts = line.split(regex);
                double[] row = new double[parts.length];
                for(int i=0; i<parts.length; i++) row[i] = Double.parseDouble(parts[i].trim());
                rows.add(row);
            }
        }
        return rows;
    }

    private boolean loadFromExcel(String filepath) throws IOException {
        // ... (Mismo código de Excel que te pasé antes, asegúrate de tener los imports)
        // Por brevedad no lo repito entero, pero es esencial para .xlsx
        List<double[]> rows = new ArrayList<>();
        Workbook wb = filepath.endsWith(".xlsx") ? new XSSFWorkbook(new FileInputStream(filepath)) : new HSSFWorkbook(new FileInputStream(filepath));
        Sheet sheet = wb.getSheetAt(0);
        for (Row row : sheet) {
             List<Double> rowData = new ArrayList<>();
             for(Cell cell : row) {
                 if(cell.getCellType() == CellType.NUMERIC) rowData.add(cell.getNumericCellValue());
                 else if(cell.getCellType() == CellType.STRING) {
                     try { rowData.add(Double.parseDouble(cell.getStringCellValue())); } catch(Exception e){}
                 }
             }
             if(!rowData.isEmpty()) {
                 double[] arr = new double[rowData.size()];
                 for(int i=0; i<arr.length;i++) arr[i] = rowData.get(i);
                 rows.add(arr);
             }
        }
        wb.close();
        return processLoadedData(rows, "Excel");
    }

    private boolean processLoadedData(List<double[]> rows, String format) {
        if (rows.isEmpty()) return false;
        int cols = rows.get(0).length;
        this.transitionMatrix = new double[rows.size()][cols];
        for (int i = 0; i < rows.size(); i++) this.transitionMatrix[i] = rows.get(i);
        validationLog.add("✓ Archivo " + format + " cargado.");
        return validateTransitionMatrix();
    }

    
    
    private String arrayToString(double[] arr) {
        StringBuilder sb = new StringBuilder("[");
        for(int i=0;i<arr.length;i++) sb.append(String.format("%.4f", arr[i])).append(i<arr.length-1?", ":"");
        sb.append("]");
        return sb.toString();
    }
}