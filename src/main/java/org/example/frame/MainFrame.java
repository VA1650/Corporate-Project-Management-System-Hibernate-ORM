package org.example.frame;

import org.example.service.DataService;
import org.example.user.User;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MainFrame extends JFrame implements ActionListener {

    private final JButton viewButton;
    private final JButton insertButton;
    private final JButton deleteButton;
    private final JButton createTableButton; // Новая кнопка
    private final ViewFrame viewFrame;
    private final InsertFrame insertFrame;
    private final DeleteFrame deleteFrame;
    private final CreateTableFrame createTableFrame; // Новый фрейм

    public MainFrame(User user) {
        super("Main Frame");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 200);
        setLayout(new FlowLayout());

        DataService dataService = new DataService();
        viewFrame = new ViewFrame("View Data", dataService, user);
        insertFrame = new InsertFrame("Insert Data", dataService);
        deleteFrame = new DeleteFrame("Delete Data", dataService, user);
        createTableFrame = new CreateTableFrame("Create Table", dataService); // Инициализируем новый фрейм

        viewButton = new JButton("View Data");
        insertButton = new JButton("Insert Data");
        deleteButton = new JButton("Delete Data");
        createTableButton = new JButton("Create Table"); // Новая кнопка

        viewButton.addActionListener(this);
        insertButton.addActionListener(this);
        deleteButton.addActionListener(this);
        createTableButton.addActionListener(this); // Добавляем слушатель для новой кнопки

        add(viewButton);
        add(insertButton);
        add(deleteButton);
        add(createTableButton); // Добавляем кнопку на панель

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                System.out.println("Closing Main Frame");
                // Важно закрыть Hibernate при завершении работы всего приложения
                // Если DataService создается один раз, можно вызвать shutdown() здесь.
                // HibernateUtil.shutdown(); // Лучше вызывать там, где он инициализировался, или через DataService
                // Например, можно добавить метод shutdown() в DataService
                // dataService.shutdownHibernate();
            }
        });

        setVisible(true);     }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == viewButton) {
            viewFrame.setVisible(true);
            insertFrame.setVisible(false);
            deleteFrame.setVisible(false);
            createTableFrame.setVisible(false);
        } else if (e.getSource() == insertButton) {
            insertFrame.setVisible(true);
            viewFrame.setVisible(false);
            deleteFrame.setVisible(false);
            createTableFrame.setVisible(false);
        } else if (e.getSource() == deleteButton) {
            deleteFrame.setVisible(true);
            viewFrame.setVisible(false);
            insertFrame.setVisible(false);
            createTableFrame.setVisible(false);
        } else if (e.getSource() == createTableButton) { // Обработка новой кнопки
            createTableFrame.setVisible(true);
            viewFrame.setVisible(false);
            insertFrame.setVisible(false);
            deleteFrame.setVisible(false);
        }
    }

    public static void main(String[] args) {
        User user = new User("Admin", true, true, true, true); // Для создания таблиц нужен администратор
        SwingUtilities.invokeLater(() -> {
            MainFrame mainFrame = new MainFrame(user);

            // При завершении работы приложения, корректно закрываем Hibernate
            mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            mainFrame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    org.example.util.HibernateUtil.shutdown(); // Вызываем shutdown из HibernateUtil
                }
            });
        });
    }
}

