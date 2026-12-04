package model;

public class LiniaComanda {
    private int id;
    private int comandaId;
    private int producteId;
    private int quantitat;
    private double preuUnitari;

    public LiniaComanda() {}

    public LiniaComanda(int id, int comandaId, int producteId, int quantitat, double preuUnitari) 
    {
        this.id = id;
        this.comandaId = comandaId;
        this.producteId = producteId;
        this.quantitat = quantitat;
        this.preuUnitari = preuUnitari;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getComandaId() { return comandaId; }
    public void setComandaId(int comandaId) { this.comandaId = comandaId; }
    public int getProducteId() { return producteId; }
    public void setProducteId(int producteId) { this.producteId = producteId; }
    public int getQuantitat() { return quantitat; }
    public void setQuantitat(int quantitat) { this.quantitat = quantitat; }
    public double getPreuUnitari() { return preuUnitari; }
    public void setPreuUnitari(double preuUnitari) { this.preuUnitari = preuUnitari; }

    @Override
    public String toString() 
    {
        return String.format("Línia %d - comanda %d - producte %d x%d a %.2f €",
                id, comandaId, producteId, quantitat, preuUnitari);
    }
}
