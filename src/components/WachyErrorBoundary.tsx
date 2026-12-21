import * as React from 'react';
import { logReactError } from '../utils/crashReporting';
import { AlertTriangle, RefreshCw } from 'lucide-react';

interface Props {
  children: React.ReactNode;
  themeMode?: 'dark' | 'light';
}

interface State {
  hasError: boolean;
  error?: Error;
}

export class WachyErrorBoundary extends React.Component<Props, State> {
  constructor(props: Props) {
    super(props);
    this.state = { hasError: false };
  }

  static getDerivedStateFromError(error: Error): State {
    return { hasError: true, error };
  }

  componentDidCatch(error: Error, errorInfo: React.ErrorInfo) {
    logReactError('ErrorBoundary', error.message, errorInfo);
  }

  render() {
    if (this.state.hasError) {
      const isLight = this.props.themeMode === 'light';
      return (
        <div className={`flex-1 flex flex-col items-center justify-center p-6 text-center select-none h-full ${isLight ? 'bg-slate-50 text-slate-900' : 'bg-[#121220] text-white'}`}>
          <div className="w-14 h-14 rounded-2xl bg-rose-500/15 text-rose-400 flex items-center justify-center mb-4">
            <AlertTriangle className="w-7 h-7" />
          </div>
          <h3 className="text-base font-bold mb-1">Rendering Recovery Caught an Error</h3>
          <p className={`text-xs max-w-xs mb-5 leading-relaxed ${isLight ? 'text-slate-500' : 'text-slate-400'}`}>
            Wachy safely caught an unexpected rendering exception to keep your session stable.
          </p>
          <button
            onClick={() => this.setState({ hasError: false, error: undefined })}
            className="px-5 py-2.5 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-xs font-bold shadow-md transition active:scale-95 flex items-center space-x-2"
          >
            <RefreshCw className="w-3.5 h-3.5" />
            <span>Retry & Continue</span>
          </button>
        </div>
      );
    }

    return this.props.children;
  }
}
