/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSF/JSFManagedBean.java to edit this template
 */
package org.bhaduri.machh.reports;

import jakarta.inject.Named;
import jakarta.faces.view.ViewScoped;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.farmon.farmonclient.FarmonClient;
import org.farmon.farmondto.FarmonDTO;
import org.farmon.farmondto.HarvestDTO;
import org.farmon.farmondto.HarvestSalesDTO;
import org.farmon.farmondto.SalesDTO;

/**
 *
 * @author sb
 */
@Named(value = "allSalesWithDate")
@ViewScoped
public class AllSalesWithDate implements Serializable {
    private List<HarvestSalesDTO> harvestsales;
    // --- 1. NEW VARIABLES FOR FILTERING ---
    private List<HarvestSalesDTO> filteredHarvestsales;
    private List<String> harvestOptions;
    
    public AllSalesWithDate() {
    }
    public void fillValues() {
        harvestsales = new ArrayList<>();
        FarmonDTO farmondto = new FarmonDTO();
        FarmonClient clientService = new FarmonClient();
        farmondto = clientService.callAllSalesRecordsService(farmondto);
        List<SalesDTO> allsaleslist = farmondto.getSaleslist();
        HarvestSalesDTO rec = new HarvestSalesDTO();
        float totalcost = 0;
        for (int i = 0; i < allsaleslist.size(); i++) {
            rec.setHarvestid(allsaleslist.get(i).getHarvestId());
            rec.setHarvestName(allsaleslist.get(i).getHarvestName());
            rec.setSiteid(allsaleslist.get(i).getSiteid());
            rec.setSiteName(allsaleslist.get(i).getSiteName());
            rec.setCropId(allsaleslist.get(i).getCropId());
            rec.setCropName(allsaleslist.get(i).getCropName());
            rec.setProdId(allsaleslist.get(i).getProdId());
            rec.setProductName(allsaleslist.get(i).getProductname());
            rec.setUnit(allsaleslist.get(i).getProdunit());
            rec.setSalesQty(allsaleslist.get(i).getQuantitySold());
            totalcost = Float.parseFloat(allsaleslist.get(i).getQuantitySold())*
                    Float.parseFloat(allsaleslist.get(i).getPriceperUnit());
            rec.setSalesAmtRs(allsaleslist.get(i).getPriceperUnit());
            rec.setTotalSales(String.format("%.2f",totalcost));
            rec.setSalesDt(allsaleslist.get(i).getSalesDate());
            rec.setBuyerName(allsaleslist.get(i).getBuyerName());
            harvestsales.add(rec);
            rec = new HarvestSalesDTO();
        }
        
        if (harvestsales != null) {
            harvestOptions = harvestsales.stream()
                .map(s -> s.getSiteName() + "-" + s.getHarvestName())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        }
    }

    public List<HarvestSalesDTO> getHarvestsales() {
        return harvestsales;
    }

    public void setHarvestsales(List<HarvestSalesDTO> harvestsales) {
        this.harvestsales = harvestsales;
    }

    public List<HarvestSalesDTO> getFilteredHarvestsales() {
        return filteredHarvestsales;
    }

    public void setFilteredHarvestsales(List<HarvestSalesDTO> filteredHarvestsales) {
        this.filteredHarvestsales = filteredHarvestsales;
    }

    public List<String> getHarvestOptions() {
        return harvestOptions;
    }

    public void setHarvestOptions(List<String> harvestOptions) {
        this.harvestOptions = harvestOptions;
    }
    
}
