import { zodResolver } from "@hookform/resolvers/zod";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Link, Navigate, useLocation, useNavigate } from "react-router-dom";
import { z } from "zod";
import { errorMessage, http } from "../lib/api/http";
import { useAuthStore } from "../stores/authStore";
import type { AuthResponse } from "../types/workspace";

const loginSchema = z.object({
  email: z.string().email("Email không hợp lệ."),
  password: z.string().min(1, "Vui lòng nhập mật khẩu."),
});

const registerSchema = loginSchema.extend({
  displayName: z.string().trim().min(1, "Tên hiển thị là bắt buộc.").max(100),
  password: z.string().min(8, "Mật khẩu cần ít nhất 8 ký tự.").max(72),
});

type LoginFields = z.infer<typeof loginSchema>;
type RegisterFields = z.infer<typeof registerSchema>;

interface AuthPageProps {
  mode: "login" | "register";
}

export function AuthPage({ mode }: AuthPageProps) {
  const token = useAuthStore((state) => state.token);
  const setSession = useAuthStore((state) => state.setSession);
  const navigate = useNavigate();
  const location = useLocation();
  const [requestError, setRequestError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const isRegister = mode === "register";
  const form = useForm<LoginFields | RegisterFields>({
    resolver: zodResolver(isRegister ? registerSchema : loginSchema),
    defaultValues: isRegister
      ? { email: "", password: "", displayName: "" }
      : { email: "", password: "" },
  });

  if (token) return <Navigate to="/app" replace />;

  const submit = async (values: LoginFields | RegisterFields) => {
    setLoading(true);
    setRequestError(null);
    try {
      const path = isRegister ? "/auth/register" : "/auth/login";
      const response = await http.post<AuthResponse>(path, values);
      setSession(response.data);
      const destination = (location.state as { from?: string } | null)?.from ?? "/app";
      navigate(destination, { replace: true });
    } catch (error) {
      setRequestError(errorMessage(error));
    } finally {
      setLoading(false);
    }
  };

  const fieldError = (name: "email" | "password") => {
    const error = form.formState.errors[name];
    return error?.message ? <p className="mt-1 text-sm text-red-300">{error.message}</p> : null;
  };
  const displayNameError =
    "displayName" in form.formState.errors && form.formState.errors.displayName?.message
      ? <p className="mt-1 text-sm text-red-300">{form.formState.errors.displayName.message}</p>
      : null;

  return (
    <main className="flex min-h-screen items-center justify-center bg-canvas px-4 py-10">
      <div className="w-full max-w-md rounded-2xl border border-white/10 bg-[#1e1f22] p-8 shadow-2xl">
        <div className="mb-8 text-center">
          <div className="mx-auto mb-4 grid h-14 w-14 place-items-center rounded-2xl bg-accent text-2xl font-black text-white">
            M
          </div>
          <h1 className="text-2xl font-bold text-white">{isRegister ? "Tạo tài khoản" : "Chào mừng trở lại!"}</h1>
          <p className="mt-2 text-sm text-muted">
            {isRegister ? "Bắt đầu cộng tác cùng nhóm của bạn." : "Đăng nhập để tiếp tục tới workspace."}
          </p>
        </div>

        <form className="space-y-4" onSubmit={form.handleSubmit(submit)}>
          {isRegister && (
            <label className="block text-sm font-semibold text-slate-200">
              Tên hiển thị
              <input
                autoComplete="name"
                className="field mt-2"
                {...form.register("displayName" as const)}
              />
              {displayNameError}
            </label>
          )}
          <label className="block text-sm font-semibold text-slate-200">
            Email
            <input autoComplete="email" className="field mt-2" type="email" {...form.register("email")} />
            {fieldError("email")}
          </label>
          <label className="block text-sm font-semibold text-slate-200">
            Mật khẩu
            <input
              autoComplete={isRegister ? "new-password" : "current-password"}
              className="field mt-2"
              type="password"
              {...form.register("password")}
            />
            {fieldError("password")}
          </label>

          {requestError && <p className="rounded-lg bg-red-500/10 p-3 text-sm text-red-300">{requestError}</p>}
          <button className="primary-button w-full" disabled={loading} type="submit">
            {loading ? "Đang xử lý..." : isRegister ? "Đăng ký" : "Đăng nhập"}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-muted">
          {isRegister ? "Đã có tài khoản?" : "Bạn chưa có tài khoản?"}{" "}
          <Link className="font-semibold text-indigo-300 hover:text-indigo-200" to={isRegister ? "/login" : "/register"}>
            {isRegister ? "Đăng nhập" : "Đăng ký"}
          </Link>
        </p>
      </div>
    </main>
  );
}
