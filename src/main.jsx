import React from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import App from './App';
import { AuthProvider } from './context/AuthContext';
import { SmartSeatProvider } from './context/SmartSeatContext';
import './styles/global.css';
import './styles/dashboard.css';

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <BrowserRouter>
      <AuthProvider>
        <SmartSeatProvider>
          <App />
        </SmartSeatProvider>
      </AuthProvider>
    </BrowserRouter>
  </React.StrictMode>
);
