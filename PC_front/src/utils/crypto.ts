/**
 * RSA加密工具 - 使用 node-forge 库
 * 与 Python Crypto.PublicKey.RSA + PKCS1_v1_5 完全一致
 */
import forge from "node-forge";

const MODULUS_HEX = "00b5eeb166e069920e80bebd1fea4829d3d1f3216f2aabe79b6c47a3c18dcee5fd22c2e7ac519cab59198ece036dcf289ea8201e2a0b9ded307f8fb704136eaeb670286f5ad44e691005ba9ea5af04ada5367cd724b5a26fdb5120cc95b6431604bd219c6b7d83a6f8f24b43918ea988a76f93c333aa5a20991493d4eb1117e7b1";
const EXPONENT_HEX = "010001";

export function encryptPassword(password: string): string {
  // Python: RSA.construct((int(n_hex,16), int(e_hex,16)))
  const n = new forge.jsbn.BigInteger(MODULUS_HEX, 16);
  const e = new forge.jsbn.BigInteger(EXPONENT_HEX, 16);
  const rsa = forge.pki.rsa.setPublicKey(n, e);

  // Python: PKCS1_v1_5.new(key).encrypt(password.encode('utf-8'))
  const encrypted = rsa.encrypt(password);

  // Python: binascii.hexlify(encrypted).decode()
  return forge.util.bytesToHex(encrypted);
}
