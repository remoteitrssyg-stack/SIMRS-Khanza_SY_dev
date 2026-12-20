/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */

package fungsi;

import java.awt.Color;
import java.awt.Component;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

/**
 *
 * @author Owner
 */
public class WarnaTableReg extends DefaultTableCellRenderer {
    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column){
        Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        if (row % 2 == 1){
            component.setBackground(new Color(238, 238, 238));
        }else{
            component.setBackground(new Color(255,255,255));
        }  
        
        if ((column == 1) && (table.getColumnCount() > 25)){
            Object jenisBayar = table.getValueAt(row,12);
            if((jenisBayar != null) && jenisBayar.toString().equals("BPJS Kesehatan")){
                Object finger = table.getValueAt(row,25);
                if((finger != null) && finger.toString().equals("Belum Sidik Jari")){
                    component.setBackground(new Color(210,255,139));
                }else{
                    Object noSep = table.getValueAt(row,24);
                    if((noSep != null) && noSep.toString().equals("SEP Belum Terbit")){
                        component.setBackground(new Color(219, 165, 7));
                    }
                }
            }
        }   
        return component;
    }    
}
